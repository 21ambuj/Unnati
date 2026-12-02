package com.shrishtiias.studentmanager.domain.engine

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AiDoubtEngine {

    suspend fun explainDoubt(
        doubtText: String,
        topic: String,
        apiKey: String? = null
    ): String = withContext(Dispatchers.IO) {
        val cleanDoubt = doubtText.trim()
        if (cleanDoubt.isBlank()) {
            return@withContext ""
        }

        // Do NOT generate any AI answer for casual greetings or conversational chatter
        if (!isAcademicDoubt(cleanDoubt, topic)) {
            return@withContext ""
        }

        val cleanKey = apiKey?.trim().orEmpty()
        var geminiError: String? = null
        if (cleanKey.isNotBlank()) {
            val (explanation, err) = callGeminiForDoubt(cleanDoubt, topic, cleanKey)
            if (explanation.isNotBlank()) {
                if (isNonAcademicAiOutput(explanation)) return@withContext ""
                return@withContext sanitizeAcademicResponse(explanation)
            }
            geminiError = err
        }

        // Tier 2: Free Live AI via Pollinations.ai (no API key required)
        val freeAiExplanation = callPollinationsForDoubt(cleanDoubt, topic)
        if (freeAiExplanation.isNotBlank()) {
            if (isNonAcademicAiOutput(freeAiExplanation)) return@withContext ""
            return@withContext sanitizeAcademicResponse(freeAiExplanation)
        }

        // Tier 3: Built-in Offline Academic Knowledge Base
        val offlineSolution = buildSmartAcademicSolution(cleanDoubt, topic)
        if (offlineSolution != null) {
            return@withContext sanitizeAcademicResponse(offlineSolution)
        }

        return@withContext if (cleanKey.isBlank()) {
            "Unable to reach live AI service right now. Please check your internet connection and tap 'Resolve AI' to retry, or tap 'Ask Faculty' for a direct teacher reply."
        } else {
            "Live AI could not respond (${geminiError ?: "Network/API error"}). Please check your internet connection or Gemini API key in Settings, then tap 'Resolve AI' to retry."
        }
    }

    private fun isNonAcademicAiOutput(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return true
        val lower = trimmed.lowercase()
        if (lower.contains("[non_academic]")) return true
        if (lower.startsWith("unnati academic intelligence is dedicated strictly")) return true
        if (lower.length < 360 && (
                lower.contains("please ask questions related to your batch subjects") ||
                    lower.contains("please consult your faculty in-charge") ||
                    lower.contains("ask a subject-related question") ||
                    lower.contains("not an academic") ||
                    lower.contains("not a subject-related")
                )
        ) {
            return true
        }
        return false
    }

    fun isAcademicDoubt(doubtText: String, topic: String = ""): Boolean {
        var raw = doubtText.trim().lowercase()
        if (raw.isBlank()) return false

        // If formatted as "Follow-up question on '...': <actual message>", evaluate ONLY the actual message
        val followUpMarker = "':"
        if (raw.startsWith("follow-up question on '") && raw.contains(followUpMarker)) {
            raw = raw.substringAfter(followUpMarker).trim()
            if (raw.isBlank()) return false
        }

        // Strip trailing/leading punctuation like ! . , ?
        val cleaned = raw.replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.isBlank()) return false

        val words = cleaned.split(" ").filter { it.isNotBlank() }
        if (words.isEmpty()) return false

        // 1. Exact casual / greeting single or short phrases (English + Hinglish)
        val greetingRegex = Regex(
            """^(hi+|he+y+|he+llo+|hlo+|helo+|sup|yo+|namaste|pranam|gm|gn|ok+|okay+|kk+|hmm+|hm+|bye+|good\s*(morning|afternoon|evening|night)|thanks*|thank\s*you|thx|ty|nice|cool|great|wow|lol|haha+|yes|yeah|yep|no|nope|test|testing|welcome|done|noted|present|absent|sir|mam|maam|ok\s*sir|ok\s*mam|samajh\s*gaya|samajh\s*aaya)(\s+(sir|mam|maam|bro|bhai|all|everyone|guys|friends|student|students|teacher))?$"""
        )
        if (greetingRegex.matches(cleaned)) return false

        val casualPhrases = listOf(
            "how are you", "who are you", "what is your name", "what are you", "tell me a joke",
            "sing a song", "what is the weather", "weather in", "movie review", "play a game",
            "how to make money", "tell me about yourself", "who made you", "who won the match",
            "kaise ho", "kya hal", "kya haal", "kahan ho", "kidhar ho", "kaha ho", "khana khaya",
            "samajh gaya", "samajh aa gaya", "samajh aaya", "got it", "understood sir", "understood mam",
            "good morning", "good evening", "good afternoon", "good night", "see you", "take care",
            "class today", "is there class", "when is class", "class tomorrow", "tomorrow class",
            "kal clas", "kal class", "kl clas", "kl class", "aaj clas", "aaj class", "aj clas", "aj class",
            "clas hai kya", "class hai kya", "clas h kya", "class h kya", "clas he kya", "class he kya",
            "class hogi", "class hoga", "clas hogi", "clas hoga", "kab hai class", "kab h class",
            "kitne baje class", "kitne baje", "time table", "timetable", "class timing",
            "holiday today", "holiday tomorrow", "tomorrow holiday", "today holiday",
            "kal chutti", "aaj chutti", "kal chhutti", "aaj chhutti", "chutti hai", "chhutti hai",
            "kal off", "aaj off", "off hai kya", "class off", "class cancel", "cancelled today",
            "sir coming", "mam coming", "maam coming", "sir aaye", "sir aayenge", "mam aayi", "mam aayengi",
            "attendance check", "attendance laga", "mark my attendance", "fees kitni", "fee structure",
            "fees kab", "admit card", "hall ticket", "notes bhejo", "pdf bhejo", "link bhejo",
            "join link", "meet link", "zoom link", "group link"
        )
        if (casualPhrases.any { cleaned.contains(it) }) return false

        // 2. Schedule / administrative / logistics query detection (Hinglish & English)
        val hasStrongAdminWord = words.any {
            it in setOf(
                "chutti", "chhutti", "holiday", "holidays", "timetable", "fees", "fee",
                "payment", "receipt", "attendance", "present", "absent", "bhejo",
                "canteen", "bus", "hostel", "uniform", "certificate"
            )
        }
        val hasDayOrTimeWord = words.any {
            it in setOf("baje", "kal", "kl", "aaj", "aj", "tomorrow", "today", "aayenge", "aayegi")
        }
        val hasHinglishCheckEnding = Regex("""\b(hai\s*kya|h\s*kya|he\s*kya|hai\s*ky|hogi\s*kya|hoga\s*kya|kab\s*hai|kb\s*hai|kb\s*h)\b""")
            .containsMatchIn(cleaned)
        val hasClassOrAdminTopic = Regex("""\b(clas+|class|lecture|lec|coaching|batch|off|test|exam|quiz|notes|pdf|link|sir|mam|maam)\b""")
            .containsMatchIn(cleaned)
        val hasExplicitConceptSignal = Regex(
            """\b(define|explain|derive|prove|solve|calculate|algorithm|complexity|code|program|syntax|error|exception|compile|formula|equation|theorem|difference|compare|diagram|mechanism|reaction|constitution|article|kya\s+hota\s+hai|samjhao|batao)\b"""
        ).containsMatchIn(cleaned)

        if ((hasStrongAdminWord || ((hasDayOrTimeWord || hasHinglishCheckEnding) && hasClassOrAdminTopic)) && !hasExplicitConceptSignal) {
            return false
        }

        // 3. If it's a very short 1-2 word message without a question mark or code syntax,
        //    only trigger AI if it looks like an actual academic/technical term or question starter.
        val hasQuestionMark = raw.contains("?")
        val hasCodeSyntax = raw.contains("(") || raw.contains("{") || raw.contains("=") || raw.contains(";")
        if (words.size <= 2 && !hasQuestionMark && !hasCodeSyntax) {
            val academicKeywords = setOf(
                "what", "why", "how", "when", "where", "define", "explain", "difference",
                "binary", "search", "tree", "bst", "avl", "graph", "bfs", "dfs", "dijkstra",
                "sort", "quicksort", "mergesort", "stack", "queue", "linked", "array", "recursion",
                "dp", "memoization", "sql", "dbms", "acid", "normalization", "join", "index",
                "process", "thread", "deadlock", "paging", "semaphore", "mutex", "scheduling",
                "oop", "inheritance", "polymorphism", "encapsulation", "abstraction", "interface",
                "pointer", "memory", "calculus", "derivative", "integration", "matrix", "probability",
                "tcp", "udp", "osi", "http", "https", "dns", "ip", "kotlin", "java", "python",
                "algorithm", "complexity", "bigo", "hash", "hashmap", "trie", "heap", "polity",
                "constitution", "article", "economy", "history", "physics", "chemistry", "biology",
                "photosynthesis", "thermodynamics", "quantum", "react", "android", "compose", "firebase"
            )
            if (words.none { academicKeywords.contains(it) }) {
                return false
            }
        }

        return true
    }

    private fun callGeminiForDoubt(doubtText: String, topic: String, apiKey: String): Pair<String, String?> {
        val models = listOf("gemini-2.0-flash", "gemini-2.5-flash", "gemini-1.5-flash")
        var lastError: String? = null
        for (model in models) {
            try {
                val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
                val conn = URL(endpoint).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 8000
                conn.readTimeout = 12000
                conn.doOutput = true

                val prompt = """
You are UNNATI ACADEMIC INTELLIGENCE, a strict educational tutor for students in the batch "$topic".
Student message:
"$doubtText"

STRICT SCOPE GATE (CHECK THIS FIRST BEFORE ANSWERING):
You ONLY answer genuine educational, academic subject, coding, engineering, science, mathematics, humanities, or exam-syllabus doubts.
You MUST REJECT any non-educational message in English, Hindi, or Hinglish, including:
- Class timings, holidays, cancellations, teacher presence (e.g. "kal clas hai kya", "aaj off hai kya", "is there class tomorrow", "sir aayenge kya", "kitne baje hai")
- Attendance, fees, forms, roll numbers, links/PDF requests ("notes bhejo", "meet link", "attendance laga do")
- Greetings, casual chat, jokes, weather, gossip, or personal advice ("hi", "hello", "kaise ho")
- Note: Do NOT confuse Hinglish "class/clas" (scheduled lecture) with OOP "class" unless the user explicitly asks about OOP/Java/Kotlin/C++/Python class concepts.
If the message is NOT a genuine educational/subject doubt, output ONLY this exact tag and NOTHING else:
[NON_ACADEMIC]

If and ONLY IF it IS a genuine educational/academic doubt:
1. Give a substantive, direct, and complete academic answer with concrete technical explanation and facts.
2. Formatting rules:
- Do NOT use markdown headers (###) or asterisks (**).
- Whenever providing code or SQL queries, ALWAYS wrap the code inside triple backtick code blocks with the language name (e.g. ```python or ```kotlin or ```java or ```sql).
- Do NOT include filler phrases like "Certainly!", "Here is the explanation", or "As an AI".
- Organize your response cleanly into the following 4 section headers in capital letters:

CONCEPT OVERVIEW:
Provide a clear, direct, and authoritative explanation answering the core question in 2 to 3 sentences.

STEP-BY-STEP EXPLANATION:
Provide 3 to 5 clear, numbered points explaining the detailed mechanism, theory, derivation, or logic.

PRACTICAL EXAMPLE:
Provide an actual concrete code snippet, numerical computation, or real-world technical implementation illustrating the answer clearly.

IMPORTANT POINTS TO REMEMBER:
• State a key exam insight, common pitfall, or edge condition.
• State a best-practice rule or sanity check.
                """.trimIndent()

                val jsonBody = JSONObject().apply {
                    val parts = JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    }
                    val contents = JSONArray().apply {
                        put(JSONObject().apply { put("parts", parts) })
                    }
                    put("contents", contents)
                }

                OutputStreamWriter(conn.outputStream).use { it.write(jsonBody.toString()) }

                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    val root = JSONObject(responseText)
                    val candidates = root.getJSONArray("candidates")
                    if (candidates.length() > 0) {
                        val content = candidates.getJSONObject(0).getJSONObject("content")
                        val text = content.getJSONArray("parts").getJSONObject(0).getString("text")
                        if (text.isNotBlank()) return text.trim() to null
                    }
                } else {
                    val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                    lastError = "HTTP ${conn.responseCode}"
                    Log.w("AiDoubtEngine", "Model $model returned HTTP ${conn.responseCode}: $err")
                }
            } catch (e: Exception) {
                lastError = e.message ?: "Network error"
                Log.w("AiDoubtEngine", "Failed with model $model: ${e.message}")
            }
        }
        return "" to lastError
    }

    private fun callPollinationsForDoubt(doubtText: String, topic: String): String {
        val systemPrompt = """
You are UNNATI ACADEMIC INTELLIGENCE, a strict educational tutor.
STRICT SCOPE GATE:
Only answer genuine educational, curriculum, subject-concept, coding, science, math, or exam doubts.
If the message is casual chat, greetings, or class/batch logistics in English or Hinglish (such as "kal clas hai kya", "aaj off hai kya", "notes bhejo", "sir aayenge kya", "fees", "attendance", "timing", "hello"), output ONLY this exact tag and nothing else:
[NON_ACADEMIC]

For genuine educational doubts ONLY, answer directly and accurately without markdown # headers or ** bold asterisks.
Whenever including code or SQL, ALWAYS wrap it inside fenced code blocks with the language name (e.g. ```python or ```kotlin or ```sql).
Organize cleanly into:
CONCEPT OVERVIEW: (2-3 clear sentences directly answering the question)
STEP-BY-STEP EXPLANATION: (numbered points)
PRACTICAL EXAMPLE: (concrete code block or worked example)
IMPORTANT POINTS TO REMEMBER: (bullet points using •)
        """.trimIndent()

        val userPrompt = "Batch/Subject: $topic\nStudent Question: $doubtText"

        // 1. Try OpenAI-compatible POST endpoint
        val postEndpoints = listOf(
            "https://gen.pollinations.ai/v1/chat/completions",
            "https://text.pollinations.ai/openai"
        )
        for (endpoint in postEndpoints) {
            try {
                val conn = URL(endpoint).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 9000
                conn.readTimeout = 16000
                conn.doOutput = true

                val jsonBody = JSONObject().apply {
                    put("model", "openai")
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", systemPrompt)
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", userPrompt)
                        })
                    })
                }
                OutputStreamWriter(conn.outputStream).use { it.write(jsonBody.toString()) }

                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    if (!responseText.trimStart().startsWith("<")) {
                        val root = JSONObject(responseText)
                        val choices = root.optJSONArray("choices")
                        if (choices != null && choices.length() > 0) {
                            val text = choices.getJSONObject(0)
                                .optJSONObject("message")
                                ?.optString("content")
                                .orEmpty()
                            if (text.isNotBlank()) return text.trim()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("AiDoubtEngine", "Pollinations POST ($endpoint) failed: ${e.message}")
            }
        }

        // 2. Fallback: Direct GET text endpoint
        try {
            val encodedPrompt = java.net.URLEncoder.encode(
                "$systemPrompt\n\n$userPrompt",
                "UTF-8"
            )
            val getUrl = "https://text.pollinations.ai/$encodedPrompt?model=openai"
            val conn = URL(getUrl).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 9000
            conn.readTimeout = 16000
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val text = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }.trim()
                if (text.isNotBlank() && !text.startsWith("<") && !text.contains("502 Bad Gateway", ignoreCase = true)) {
                    return text
                }
            }
        } catch (e: Exception) {
            Log.w("AiDoubtEngine", "Pollinations GET failed: ${e.message}")
        }

        return ""
    }

    fun sanitizeAcademicResponse(raw: String): String {
        if (raw.isBlank()) return ""
        // Preserve ```...``` fenced code blocks while cleaning prose markdown
        val codeBlocks = mutableListOf<String>()
        val protected = Regex("""```[\s\S]*?```""").replace(raw) { match ->
            val idx = codeBlocks.size
            codeBlocks.add(match.value.trim())
            "__CODE_BLOCK_${idx}__"
        }

        var cleaned = protected
            // Remove markdown headers (### Title) without stripping #include
            .replace(Regex("""(?m)^#{1,6}\s+"""), "")
            // Remove bold/italic markers (***, **)
            .replace("***", "")
            .replace("**", "")
            // Remove meta phrases
            .replace(Regex("""(?i)^(as an ai|here is (the|your)|sure,? here is|certainly!|below is).*?\n"""), "")
            // Remove prompt leaks in parentheses and brackets
            .replace("(Explain what this concept actually is and why it exists)", "")
            .replace("(Clear explanation answering their exact question directly with mathematical formulas or pseudo-code if relevant)", "")
            .replace("(A concrete illustrative example with clear comments)", "")
            .replace("(Mistakes students typically make here)", "")
            .replace("(One quick question for the student to confirm understanding)", "")
            .replace("[Explain the core concept directly in 2-3 clean, clear sentences.]", "")
            .replace("[First key step or point]", "")
            .replace("[Second key step or point]", "")
            .replace("[Third key step or point]", "")
            .replace("[Fourth key step or point]", "")
            .replace("[Give a clear illustrative code snippet or worked mathematical example in clean plain text.]", "")
            .replace("[Key exam tip or common pitfall]", "")
            .replace("[Quick verification rule]", "")
            // Remove emojis from section headers
            .replace("📌", "")
            .replace("💡", "")
            .replace("💻", "")
            .replace("⚠️", "")
            .replace("📝", "")
            // Normalize bullet points to clean •
            .replace(Regex("""(?m)^[\*\-]\s+"""), "• ")
            // Normalize excessive whitespace
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()

        codeBlocks.forEachIndexed { idx, block ->
            cleaned = cleaned.replace("__CODE_BLOCK_${idx}__", "\n$block\n")
        }
        return cleaned.replace(Regex("""\n{3,}"""), "\n\n").trim()
    }

    private fun buildSmartAcademicSolution(doubtText: String, topic: String): String? {
        val lower = doubtText.lowercase()

        val isBinarySearch = lower.contains("binary search")
        val isTree = lower.contains("tree") || lower.contains("bst") || lower.contains("traversal")
        val isGraph = lower.contains("graph") || lower.contains("bfs") || lower.contains("dfs") || lower.contains("dijkstra")
        val isSort = lower.contains("sort") || lower.contains("quicksort") || lower.contains("mergesort")
        val isStackQueue = lower.contains("stack") || lower.contains("queue")
        val isDp = lower.contains("dp") || lower.contains("dynamic programming") || lower.contains("memo")
        val isDbms = lower.contains("sql") || lower.contains("database") || lower.contains("acid") || lower.contains("normal") || lower.contains("join")
        val isOs = lower.contains("process") || lower.contains("thread") || lower.contains("deadlock") || lower.contains("paging") || lower.contains("semaphore")
        val isOop = lower.contains("oop") || lower.contains("inheritance") || lower.contains("polymorphism") || lower.contains("encapsulation") || lower.contains("interface")
        val isPointer = lower.contains("pointer") || lower.contains("memory") || lower.contains("leak")
        val isMath = lower.contains("derivative") || lower.contains("integration") || lower.contains("matrix") || lower.contains("probability") || lower.contains("calculus")
        val isNetwork = lower.contains("network") || lower.contains("tcp") || lower.contains("udp") || lower.contains("osi") || lower.contains("http") || lower.contains("ip")

        return when {
            isBinarySearch -> """
CONCEPT OVERVIEW:
Binary Search is an efficient logarithmic-time algorithm (O(log n)) for locating a target value within a sorted collection. It works on the Divide and Conquer principle by repeatedly comparing the target to the middle element and halving the search space.

STEP-BY-STEP EXPLANATION:
1. Input Prerequisite: The array must be sorted in ascending order.
2. Index Pointers: Maintain boundary pointers, low at 0 and high at n - 1.
3. Midpoint Calculation: Compute mid as low + (high - low) / 2 to prevent 32-bit signed integer overflow.
4. Comparison Logic: If arr[mid] equals target, the item is found. If arr[mid] is less than target, search the right half by setting low = mid + 1. If arr[mid] is greater, search the left half by setting high = mid - 1.
5. Termination: Repeat while low is less than or equal to high. If low exceeds high, the target does not exist in the array.

PRACTICAL EXAMPLE:
```kotlin
fun binarySearch(arr: IntArray, target: Int): Int {
    var low = 0
    var high = arr.size - 1
    while (low <= high) {
        val mid = low + (high - low) / 2
        when {
            arr[mid] == target -> return mid
            arr[mid] < target -> low = mid + 1
            else -> high = mid - 1
        }
    }
    return -1
}
```

IMPORTANT POINTS TO REMEMBER:
• Always use low + (high - low) / 2 instead of (low + high) / 2 to avoid integer overflow in large datasets.
• Use low <= high in the while loop condition so single-element ranges are not skipped.
            """.trimIndent()

            isTree -> """
CONCEPT OVERVIEW:
A Binary Search Tree (BST) is a hierarchical node-based data structure where for every node X, all keys in its left subtree are strictly less than X.key, and all keys in its right subtree are strictly greater than X.key. In-order traversal of a BST always visits elements in sorted ascending order.

STEP-BY-STEP EXPLANATION:
1. Search Operation: Start at the root. If the target is smaller than the current node key, move to the left child. If larger, move to the right child. Average time complexity is O(log n).
2. Insertion Operation: Follow the search path until reaching a null pointer, then attach the new node as a child.
3. Deletion Cases: Deleting a node with 0 children simply removes it. A node with 1 child is replaced by its child. A node with 2 children is replaced by its in-order successor (minimum in right subtree).
4. Standard Traversals: In-order traversal produces sorted output (Left -> Node -> Right). Pre-order traversal is used for tree cloning (Node -> Left -> Right). Post-order traversal is used for deletion (Left -> Right -> Node).

PRACTICAL EXAMPLE:
```kotlin
class TreeNode(var key: Int) {
    var left: TreeNode? = null
    var right: TreeNode? = null
}
```

IMPORTANT POINTS TO REMEMBER:
• Inserting already sorted data into a regular BST produces a degenerate tree with O(n) performance. Use self-balancing trees like AVL or Red-Black trees for guaranteed O(log n) performance.
• In-order successor is always the smallest node in the right subtree.
            """.trimIndent()

            isGraph -> """
CONCEPT OVERVIEW:
A Graph is a non-linear data structure consisting of vertices (nodes) connected by edges. Graph traversals explore the relationship network systematically using either Breadth-First Search (BFS) for shortest paths in unweighted graphs or Depth-First Search (DFS) for backtracking and cycle detection.

STEP-BY-STEP EXPLANATION:
1. Graph Representation: Adjacency Lists are preferred for sparse graphs with O(V + E) space. Adjacency Matrices use O(V^2) space and allow O(1) edge lookups.
2. Breadth-First Search (BFS): Uses a First-In-First-Out Queue. It visits nodes level by level and finds the shortest path in unweighted graphs.
3. Depth-First Search (DFS): Uses a Stack or recursion. It explores as deep as possible along each branch before backtracking.
4. Cycle Detection: In directed graphs, a cycle exists if a back-edge is encountered during DFS (tracked via a recursion call stack). In undirected graphs, a cycle exists if an adjacent visited node is not the parent.

PRACTICAL EXAMPLE:
Queue-based BFS traversal:
1. Enqueue starting node and mark it as visited.
2. While queue is not empty, dequeue current vertex u.
3. For every unvisited neighbor v of u, mark v as visited and enqueue v.

IMPORTANT POINTS TO REMEMBER:
• Always maintain a visited set or boolean array to prevent infinite loops in cyclic graphs.
• Dijkstra algorithm requires non-negative edge weights; use Bellman-Ford if negative weight edges exist.
            """.trimIndent()

            isSort -> """
CONCEPT OVERVIEW:
Sorting arranges elements of a list in a specified order. QuickSort and MergeSort are Divide and Conquer algorithms offering O(n log n) efficiency, outperforming simple O(n^2) algorithms like Bubble Sort and Insertion Sort.

STEP-BY-STEP EXPLANATION:
1. MergeSort: Divides the array into two halves, recursively sorts both halves, and merges the sorted halves using a two-pointer merge routine. It guarantees O(n log n) in all cases but requires O(n) auxiliary memory.
2. QuickSort: Selects a pivot element, partitions the array such that elements smaller than the pivot are on the left and larger on the right, and recursively sorts the sub-arrays.
3. In-Place vs Out-of-Place: QuickSort sorts in-place (O(log n) call stack space), whereas standard MergeSort requires extra array allocation.
4. Stability: MergeSort is stable (preserves original order of equal elements); standard QuickSort is not stable.

PRACTICAL EXAMPLE:
QuickSort Partitioning Rule:
1. Choose last element as pivot: val pivot = arr[high]
2. Maintain index i = low - 1.
3. For j from low to high - 1: if arr[j] < pivot, increment i and swap arr[i] with arr[j].
4. Swap arr[i + 1] with arr[high]. Return i + 1 as partition index.

IMPORTANT POINTS TO REMEMBER:
• QuickSort degrades to O(n^2) if the pivot is consistently the smallest or largest element. Mitigate this by choosing a random pivot or median-of-three.
• For linked lists, MergeSort is preferred because elements can be merged in O(1) extra space.
            """.trimIndent()

            isStackQueue -> """
CONCEPT OVERVIEW:
Stacks and Queues are fundamental linear data structures with constrained access rules. A Stack operates on the Last-In-First-Out (LIFO) model, while a Queue operates on the First-In-First-Out (FIFO) model.

STEP-BY-STEP EXPLANATION:
1. Stack Operations: Push inserts at top; Pop removes top; Peek reads top without removal. All run in O(1) time.
2. Stack Use Cases: Function call execution, undo operations, expression evaluation, and parenthesis balancing.
3. Queue Operations: Enqueue appends at the rear; Dequeue extracts from the front. Both run in O(1) time.
4. Queue Use Cases: CPU task scheduling, print spooling, and Breadth-First Search (BFS) graph traversal.

PRACTICAL EXAMPLE:
```kotlin
fun isBalanced(s: String): Boolean {
    val stack = ArrayDeque<Char>()
    for (ch in s) {
        when (ch) {
            '(', '{', '[' -> stack.push(ch)
            ')' -> if (stack.isEmpty() || stack.pop() != '(') return false
            '}' -> if (stack.isEmpty() || stack.pop() != '{') return false
            ']' -> if (stack.isEmpty() || stack.pop() != '[') return false
        }
    }
    return stack.isEmpty()
}
```

IMPORTANT POINTS TO REMEMBER:
• Always check for stack underflow (empty check before pop) and queue underflow.
• Prefer ArrayDeque over the legacy java.util.Stack in Java and Kotlin to eliminate unnecessary synchronization overhead.
            """.trimIndent()

            isDp -> """
CONCEPT OVERVIEW:
Dynamic Programming (DP) solves complex optimization problems by decomposing them into overlapping subproblems and storing subproblem results to eliminate redundant computation. It applies when problems exhibit Optimal Substructure and Overlapping Subproblems.

STEP-BY-STEP EXPLANATION:
1. Top-Down (Memoization): Recursive exploration from target state down to base cases, storing results in a cache or table.
2. Bottom-Up (Tabulation): Iterative computation starting from base cases and building upward to the target state.
3. State Identification: Define the parameters that uniquely identify each subproblem (e.g. dp[i] represents optimal solution for prefix of length i).
4. State Transition: Express the current state mathematically in terms of previously solved states.
5. Base Case Initialization: Define concrete known boundary values to anchor the recurrence.

PRACTICAL EXAMPLE:
Fibonacci with Tabulation (O(n) time, O(1) space):
```kotlin
fun fib(n: Int): Int {
    if (n <= 1) return n
    var prev2 = 0
    var prev1 = 1
    for (i in 2..n) {
        val curr = prev1 + prev2
        prev2 = prev1
        prev1 = curr
    }
    return prev1
}
```

IMPORTANT POINTS TO REMEMBER:
• Space optimization: If each state depends only on the previous one or two states, compress the DP array into scalar variables.
• Identify whether Greedy choice property holds before building full DP solutions, as Greedy is faster when applicable.
            """.trimIndent()

            isDbms -> """
CONCEPT OVERVIEW:
In Relational Database Management Systems (RDBMS), data integrity, consistency, and non-redundancy are governed by Normalization and the ACID Transaction Principles (Atomicity, Consistency, Isolation, Durability).

STEP-BY-STEP EXPLANATION:
1. Atomicity: Guarantees that all operations within a transaction succeed together or are rolled back completely.
2. Consistency: Ensures a transaction transitions the database from one valid state to another, upholding all constraints and foreign keys.
3. Isolation: Ensures concurrently executing transactions do not interfere with each other, avoiding dirty reads and phantom updates.
4. Durability: Guarantees that once a transaction commits, its modifications are permanently recorded on non-volatile storage.
5. Normalization Stages:
   - First Normal Form (1NF): Each column contains atomic, indivisible values with no repeating groups.
   - Second Normal Form (2NF): Meets 1NF and eliminates partial dependency (all non-key columns depend on the entire primary key).
   - Third Normal Form (3NF): Meets 2NF and eliminates transitive functional dependencies (no non-key attribute depends on another non-key attribute).

PRACTICAL EXAMPLE:
Transaction Demarcation in SQL:
```sql
BEGIN TRANSACTION;
UPDATE Accounts SET balance = balance - 500 WHERE account_id = 101;
UPDATE Accounts SET balance = balance + 500 WHERE account_id = 202;
COMMIT;
```

IMPORTANT POINTS TO REMEMBER:
• Primary Key enforces both uniqueness and non-null constraints, whereas a Unique constraint permits null values.
• Creating database indexes on foreign keys and frequently queried filter columns accelerates SELECT performance from O(n) table scans to O(log n) B-Tree lookups.
            """.trimIndent()

            isOs -> """
CONCEPT OVERVIEW:
An Operating System acts as an intermediary between computer hardware and the user. Core operating system responsibilities include CPU Scheduling, Process Synchronization, Memory Management through Paging, and Deadlock Prevention.

STEP-BY-STEP EXPLANATION:
1. Process vs Thread: A process is an independent executing program with its own virtual address space. A thread is a lightweight execution unit within a process that shares code, data, and open files with sibling threads.
2. Process Synchronization: When multiple threads access shared resources concurrently, race conditions occur. Critical sections must be protected using mutexes or semaphores.
3. Deadlock Necessary Conditions (Coffman Conditions):
   - Mutual Exclusion: At least one resource is non-shareable.
   - Hold and Wait: A process holds resources while requesting additional ones.
   - No Preemption: Resources cannot be forcibly confiscated from a process.
   - Circular Wait: A closed chain of processes exists where each process holds a resource needed by the next.
4. Virtual Memory & Paging: Divides physical memory into fixed-size frames and virtual memory into matching pages, avoiding external fragmentation.

PRACTICAL EXAMPLE:
Semaphore Usage Pattern:
wait(semaphore) // Decrements semaphore; blocks if value <= 0
// Access Critical Section Shared Resource
signal(semaphore) // Increments semaphore; awakens waiting process

IMPORTANT POINTS TO REMEMBER:
• Deadlock can be prevented by breaking any one of the four Coffman conditions (e.g. enforcing strict resource ordering to eliminate Circular Wait).
• Thrashing occurs when a computer spends more time swapping pages into and out of memory than executing actual instructions.
            """.trimIndent()

            isOop -> """
CONCEPT OVERVIEW:
Object-Oriented Programming (OOP) organizes software design around data and objects rather than functions and sequential logic. It is built on four core pillars: Encapsulation, Abstraction, Inheritance, and Polymorphism.

STEP-BY-STEP EXPLANATION:
1. Encapsulation: Restricts direct access to an object's internal fields by keeping data private and exposing public getter and setter methods.
2. Abstraction: Hides complex internal implementation details and exposes only the necessary interface to the user through abstract classes and interfaces.
3. Inheritance: Allows a child class to inherit attributes and methods from a parent class, promoting code reuse and modularity.
4. Polymorphism: Allows entities to take multiple forms:
   - Compile-Time Polymorphism (Static): Method Overloading, where multiple methods share the same name with different parameter signatures.
   - Run-Time Polymorphism (Dynamic): Method Overriding, where a subclass provides its own specific implementation of a parent class method via virtual method dispatch.

PRACTICAL EXAMPLE:
```kotlin
abstract class Shape {
    abstract fun calculateArea(): Double
}

class Circle(val radius: Double) : Shape() {
    override fun calculateArea(): Double = Math.PI * radius * radius
}
```

IMPORTANT POINTS TO REMEMBER:
• Prefer composition over inheritance to build loosely-coupled, maintainable architectures.
• In Java and Kotlin, method overloading requires differences in parameter types or counts; varying only the return type causes a compilation error.
            """.trimIndent()

            isPointer -> """
CONCEPT OVERVIEW:
Pointers and References store the memory addresses of objects or variables. Proper pointer and memory management ensures predictable execution, eliminates null pointer dereferences, and avoids memory leaks.

STEP-BY-STEP EXPLANATION:
1. Stack vs Heap Memory: Stack stores local function variables with automatic lifecycle management. Heap stores dynamically allocated objects managed manually or by a Garbage Collector.
2. Reference Dereferencing: Accessing the underlying value at a pointer address. Dereferencing uninitialized or null addresses results in crashes (NullPointerException or Segmentation Fault).
3. Memory Leaks: Occur when allocated memory is no longer required but cannot be reclaimed because uncollected references remain active.
4. Dangling References: Occur when an address points to memory that has already been deallocated.

PRACTICAL EXAMPLE:
Safe reference access in Kotlin:
val text: String? = "Academic Doubt Engine"
val length = text?.length ?: 0 // Elvis operator safely returns 0 if reference is null

IMPORTANT POINTS TO REMEMBER:
• In managed environments (JVM/Android), memory leaks occur when long-lived objects (e.g. singletons or static variables) hold references to short-lived Activities or Contexts.
• Always release background listeners and clear callbacks in onDestroy or onCleared lifecycle events.
            """.trimIndent()

            isMath -> """
CONCEPT OVERVIEW:
Engineering Mathematics provides the theoretical foundations for computer science, cryptography, algorithms, and data analysis through Linear Algebra, Discrete Math, Probability, and Calculus.

STEP-BY-STEP EXPLANATION:
1. Linear Algebra: Vector spaces and matrices represent transformations, multidimensional data, and coordinate systems in graphics and machine learning.
2. Discrete Mathematics: Logic gates, set theory, relations, and combinatorics govern digital systems, relational databases, and algorithm correctness proofs.
3. Asymptotic Analysis: Big-O notation measures how execution time or space scales as input size n grows to infinity.
4. Probability & Statistics: Bayes theorem, distributions, and variance govern probabilistic models, decision-making algorithms, and statistical inference.

PRACTICAL EXAMPLE:
Complexity Comparison for n = 1,000,000:
• O(log n): ~20 steps (Logarithmic - extremely fast)
• O(n): 1,000,000 steps (Linear - scalable)
• O(n^2): 1,000,000,000,000 steps (Quadratic - unscalable for large inputs)

IMPORTANT POINTS TO REMEMBER:
• Big-O defines the upper bound, Big-Omega defines the lower bound, and Big-Theta defines the tight asymptotic bound.
• Matrix multiplication AB is defined only when the number of columns in A matches the number of rows in B.
            """.trimIndent()

            isNetwork -> """
CONCEPT OVERVIEW:
Computer Networks enable distributed computing systems to communicate using standard protocol suites defined across the OSI 7-Layer model and the TCP/IP architecture.

STEP-BY-STEP EXPLANATION:
1. TCP vs UDP: Transmission Control Protocol (TCP) provides reliable, ordered, error-checked packet streams with flow and congestion control. UDP provides lightweight, connectionless transmission without delivery guarantees.
2. TCP Three-Way Handshake: SYN -> SYN-ACK -> ACK establishes a synchronized bidirectional connection between client and server.
3. IP Addressing: IPv4 utilizes 32-bit addresses organized into subnets; IPv6 utilizes 128-bit addresses to eliminate address exhaustion.
4. Application Layer Protocols: HTTP/HTTPS operate on client-server request-response cycles; DNS translates human-readable domain names into IP addresses.

PRACTICAL EXAMPLE:
TCP Socket Connection Flow:
Server: socket() -> bind(port) -> listen() -> accept() -> read()/write()
Client: socket() -> connect(ip, port) -> write()/read()

IMPORTANT POINTS TO REMEMBER:
• HTTPS secures HTTP transactions by encrypting traffic over TLS/SSL using asymmetric key exchange and symmetric data encryption.
• Standard port allocations: HTTP (80), HTTPS (443), SSH (22), DNS (53).
            """.trimIndent()

            else -> null
        }
    }
}
