package com.example.crbasic.domain

import com.example.crbasic.model.CrDocument
import com.example.crbasic.model.CrParamDef
import com.example.crbasic.model.CrToken
import com.example.crbasic.model.FoldBlockType
import com.example.crbasic.model.FoldRegion
import com.example.crbasic.model.InspectedArgument
import com.example.crbasic.model.InspectedCallSite
import com.example.crbasic.model.LoggerType
import com.example.crbasic.model.OutlineItem
import com.example.crbasic.model.OutlineKind
import com.example.crbasic.model.SearchMatch
import com.example.crbasic.model.TokenType
import com.example.crbasic.model.UserRoutineDef
import java.util.UUID

object CrBasicParser {

  private data class OpenBlock(
    val startLine: Int,
    val blockType: FoldBlockType,
    val label: String
  )

  fun parseDocument(
    title: String,
    rawContent: String,
    sourceUri: String? = null,
    isSample: Boolean = false
  ): CrDocument {
    val normalized = rawContent.replace("\r\n", "\n").replace('\r', '\n')
    val lines = if (normalized.isEmpty()) listOf("") else normalized.split('\n')

    // First pass: index user-defined Sub and Function declarations so call sites anywhere in the file highlight as USER_ROUTINE
    val userRoutines = extractUserRoutines(lines)

    // Second pass: tokenize every line + extract fold regions + outline items
    val lineTokens = ArrayList<List<CrToken>>(lines.size)
    val foldRegions = mutableListOf<FoldRegion>()
    val outlineItems = mutableListOf<OutlineItem>()
    val blockStack = ArrayDeque<OpenBlock>()

    var commentStartLine = -1

    for (lineIdx in lines.indices) {
      val line = lines[lineIdx]
      val tokens = tokenizeLine(line, userRoutines)
      lineTokens.add(tokens)

      val trimmed = line.trim()
      val isCommentOnlyLine = trimmed.startsWith("'")

      if (isCommentOnlyLine) {
        if (commentStartLine == -1) {
          commentStartLine = lineIdx
        }
      } else {
        if (commentStartLine != -1 && lineIdx - commentStartLine >= 3) {
          foldRegions.add(
            FoldRegion(
              startLine = commentStartLine,
              endLine = lineIdx - 1,
              blockType = FoldBlockType.COMMENT_BLOCK,
              label = "Comment block",
              depth = blockStack.size
            )
          )
        }
        commentStartLine = -1
      }

      val codePart = stripCommentAndStrings(line).trim()
      if (codePart.isEmpty()) continue

      // Handle multi-statement lines split by ':' outside strings
      val statements = splitStatementsOutsideStrings(line)
      for (stmt in statements) {
        val cleanStmt = stmt.trim()
        if (cleanStmt.isEmpty()) continue
        val lower = cleanStmt.lowercase()

        when {
          isWordStart(lower, "beginprog") -> {
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.PROGRAM, "BeginProg"))
          }
          isWordStart(lower, "endprog") -> {
            closeMatchingBlock(blockStack, FoldBlockType.PROGRAM, lineIdx, foldRegions)
          }
          isWordStart(lower, "datatable") -> {
            val name = extractFirstParenArg(cleanStmt) ?: "DataTable"
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.DATA_TABLE, "DataTable $name"))
            outlineItems.add(
              OutlineItem(
                lineIndex = lineIdx,
                kind = OutlineKind.DATA_TABLE,
                name = name,
                signature = cleanStmt,
                detail = extractParenContent(cleanStmt)?.let { "($it)" } ?: "Data Table"
              )
            )
          }
          isWordStart(lower, "endtable") -> {
            closeMatchingBlock(blockStack, FoldBlockType.DATA_TABLE, lineIdx, foldRegions)
          }
          isWordStart(lower, "scan") -> {
            val args = extractParenContent(cleanStmt)
            val label = if (args != null) "Scan ($args)" else "Scan"
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.SCAN, label))
            outlineItems.add(
              OutlineItem(
                lineIndex = lineIdx,
                kind = OutlineKind.SCAN,
                name = "Main Scan",
                signature = cleanStmt,
                detail = args?.let { "Interval: $it" } ?: "Main Scan Loop"
              )
            )
          }
          isWordStart(lower, "nextscan") -> {
            closeMatchingBlock(blockStack, FoldBlockType.SCAN, lineIdx, foldRegions)
          }
          isWordStart(lower, "slowsequence") -> {
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.SLOW_SEQUENCE, "SlowSequence"))
            outlineItems.add(
              OutlineItem(
                lineIndex = lineIdx,
                kind = OutlineKind.SLOW_SEQUENCE,
                name = "SlowSequence",
                signature = cleanStmt,
                detail = "Background sequence"
              )
            )
          }
          isWordStart(lower, "endsequence") -> {
            closeMatchingBlock(blockStack, FoldBlockType.SLOW_SEQUENCE, lineIdx, foldRegions)
          }
          isWordStart(lower, "sub") -> {
            val name = cleanStmt.drop(3).trim().substringBefore('(').trim().ifEmpty { "Sub" }
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.SUB, "Sub $name"))
            val params = extractParenContent(cleanStmt) ?: ""
            outlineItems.add(
              OutlineItem(
                lineIndex = lineIdx,
                kind = OutlineKind.SUB,
                name = name,
                signature = cleanStmt,
                detail = if (params.isEmpty()) "Subroutine ()" else "Subroutine ($params)"
              )
            )
          }
          isWordStart(lower, "endsub") -> {
            closeMatchingBlock(blockStack, FoldBlockType.SUB, lineIdx, foldRegions)
          }
          isWordStart(lower, "function") -> {
            val name = cleanStmt.drop(8).trim().substringBefore('(').trim().ifEmpty { "Function" }
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.FUNCTION, "Function $name"))
            val params = extractParenContent(cleanStmt) ?: ""
            outlineItems.add(
              OutlineItem(
                lineIndex = lineIdx,
                kind = OutlineKind.FUNCTION,
                name = name,
                signature = cleanStmt,
                detail = if (params.isEmpty()) "Function ()" else "Function ($params)"
              )
            )
          }
          isWordStart(lower, "endfunction") -> {
            closeMatchingBlock(blockStack, FoldBlockType.FUNCTION, lineIdx, foldRegions)
          }
          isWordStart(lower, "consttable") -> {
            val name = extractFirstParenArg(cleanStmt) ?: "ConstTable"
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.CONST_TABLE, "ConstTable $name"))
            outlineItems.add(
              OutlineItem(
                lineIndex = lineIdx,
                kind = OutlineKind.CONST_TABLE,
                name = name,
                signature = cleanStmt,
                detail = "Constant Table"
              )
            )
          }
          isWordStart(lower, "endconsttable") -> {
            closeMatchingBlock(blockStack, FoldBlockType.CONST_TABLE, lineIdx, foldRegions)
          }
          isWordStart(lower, "select") && lower.contains("case") -> {
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.SELECT, cleanStmt))
          }
          isWordStart(lower, "endselect") -> {
            closeMatchingBlock(blockStack, FoldBlockType.SELECT, lineIdx, foldRegions)
          }
          isWordStart(lower, "if") && isBlockIf(cleanStmt) -> {
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.IF, cleanStmt.take(36)))
          }
          isWordStart(lower, "endif") -> {
            closeMatchingBlock(blockStack, FoldBlockType.IF, lineIdx, foldRegions)
          }
          isWordStart(lower, "for") -> {
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.FOR, cleanStmt.take(36)))
          }
          isWordStart(lower, "next") -> {
            closeMatchingBlock(blockStack, FoldBlockType.FOR, lineIdx, foldRegions)
          }
          isWordStart(lower, "do") -> {
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.DO, cleanStmt.take(36)))
          }
          isWordStart(lower, "loop") -> {
            closeMatchingBlock(blockStack, FoldBlockType.DO, lineIdx, foldRegions)
          }
          isWordStart(lower, "while") -> {
            blockStack.addLast(OpenBlock(lineIdx, FoldBlockType.WHILE, cleanStmt.take(36)))
          }
          isWordStart(lower, "wend") -> {
            closeMatchingBlock(blockStack, FoldBlockType.WHILE, lineIdx, foldRegions)
          }
        }
      }
    }

    if (commentStartLine != -1 && lines.size - commentStartLine >= 3) {
      foldRegions.add(
        FoldRegion(
          startLine = commentStartLine,
          endLine = lines.lastIndex,
          blockType = FoldBlockType.COMMENT_BLOCK,
          label = "Comment block",
          depth = blockStack.size
        )
      )
    }

    // Deduplicate if two blocks somehow start on the same line (keep outer)
    val dedupedFolds = foldRegions
      .filter { it.endLine > it.startLine }
      .sortedWith(compareBy<FoldRegion> { it.startLine }.thenByDescending { it.endLine })
      .distinctBy { it.startLine }

    val detectedLogger = detectLoggerType(title, lines)

    return CrDocument(
      id = UUID.randomUUID().toString(),
      title = title,
      loggerType = detectedLogger,
      lines = lines,
      lineTokens = lineTokens,
      foldRegions = dedupedFolds,
      outlineItems = outlineItems,
      userRoutines = userRoutines,
      sourceUri = sourceUri,
      isSample = isSample
    )
  }

  private fun detectLoggerType(title: String, lines: List<String>): LoggerType {
    val byExt = LoggerType.fromFileName(title)
    if (byExt != LoggerType.UNKNOWN) return byExt
    val headerText = lines.take(25).joinToString(" ").uppercase()
    return when {
      headerText.contains("CR1000X") || headerText.contains("CR1X") -> LoggerType.CR1X
      headerText.contains("CR6") -> LoggerType.CR6
      headerText.contains("CR3000") -> LoggerType.CR3000
      headerText.contains("CR1000") -> LoggerType.CR1000
      headerText.contains("CR300") || headerText.contains("CR350") -> LoggerType.CR300
      headerText.contains("CR800") || headerText.contains("CR850") -> LoggerType.CR800
      else -> LoggerType.CRB
    }
  }

  private fun extractUserRoutines(lines: List<String>): Map<String, UserRoutineDef> {
    val routines = mutableMapOf<String, UserRoutineDef>()
    val regex = Regex("""^\s*(Sub|Function)\s+([A-Za-z_][A-Za-z0-9_]*)\s*(?:\(([^)]*)\))?(?:\s+As\s+([A-Za-z0-9_* ]+))?""", RegexOption.IGNORE_CASE)
    for (i in lines.indices) {
      val clean = stripCommentOnly(lines[i])
      val match = regex.find(clean) ?: continue
      val kind = match.groupValues[1]
      val name = match.groupValues[2]
      val rawParams = match.groupValues[3]
      val retType = match.groupValues[4].trim().ifEmpty { null }
      val paramList = if (rawParams.isBlank()) {
        emptyList()
      } else {
        rawParams.split(',').map { it.trim() }.filter { it.isNotEmpty() }
      }
      routines[name.lowercase()] = UserRoutineDef(
        name = name,
        isFunction = kind.equals("Function", ignoreCase = true),
        lineIndex = i,
        returnType = retType,
        parameters = paramList,
        rawSignature = clean.trim()
      )
    }
    return routines
  }

  private fun tokenizeLine(line: String, userRoutines: Map<String, UserRoutineDef>): List<CrToken> {
    if (line.isEmpty()) return emptyList()
    val tokens = mutableListOf<CrToken>()
    var i = 0
    val n = line.length

    while (i < n) {
      val ch = line[i]

      // Whitespace
      if (ch.isWhitespace()) {
        val start = i
        while (i < n && line[i].isWhitespace()) i++
        tokens.add(CrToken(start, i, TokenType.PLAIN))
        continue
      }

      // Comment (' to end of line)
      if (ch == '\'') {
        tokens.add(CrToken(i, n, TokenType.COMMENT))
        break
      }

      // Preprocessor directive (#If, #Else, #EndIf, #Const)
      if (ch == '#') {
        val start = i
        i++
        while (i < n && (line[i].isLetterOrDigit() || line[i] == '_')) i++
        tokens.add(CrToken(start, i, TokenType.PREPROCESSOR))
        continue
      }

      // String literal "..."
      if (ch == '"') {
        val start = i
        i++
        while (i < n) {
          if (line[i] == '"') {
            i++
            if (i < n && line[i] == '"') {
              i++ // escaped quote
            } else {
              break
            }
          } else {
            i++
          }
        }
        tokens.add(CrToken(start, i, TokenType.STRING))
        continue
      }

      // Hex literal &H...
      if (ch == '&' && i + 1 < n && (line[i + 1] == 'H' || line[i + 1] == 'h' || line[i + 1] == 'B' || line[i + 1] == 'b')) {
        val start = i
        i += 2
        while (i < n && line[i].isLetterOrDigit()) i++
        tokens.add(CrToken(start, i, TokenType.NUMBER))
        continue
      }

      // Numeric literal
      if (ch.isDigit() || (ch == '.' && i + 1 < n && line[i + 1].isDigit())) {
        val start = i
        while (i < n && (line[i].isDigit() || line[i] == '.')) i++
        if (i < n && (line[i] == 'e' || line[i] == 'E')) {
          i++
          if (i < n && (line[i] == '+' || line[i] == '-')) i++
          while (i < n && line[i].isDigit()) i++
        }
        tokens.add(CrToken(start, i, TokenType.NUMBER))
        continue
      }

      // Identifier / Keyword / Instruction / Constant
      if (ch.isLetter() || ch == '_') {
        val start = i
        while (i < n && (line[i].isLetterOrDigit() || line[i] == '_')) i++
        val word = line.substring(start, i)
        val lower = word.lowercase()

        val builtIn = CrBasicInstructionCatalog.find(word)
        val userRoutine = userRoutines[lower]

        val tokenType = when {
          builtIn != null -> TokenType.INSTRUCTION
          userRoutine != null -> TokenType.USER_ROUTINE
          CrBasicInstructionCatalog.keywords.contains(lower) -> TokenType.KEYWORD
          CrBasicInstructionCatalog.constants.contains(lower) -> TokenType.CONSTANT
          else -> TokenType.PLAIN
        }
        val symbolKey = if (builtIn != null || userRoutine != null) word else null
        tokens.add(CrToken(start, i, tokenType, symbolKey))
        continue
      }

      // Operators / Punctuation
      val start = i
      i++
      tokens.add(CrToken(start, i, TokenType.OPERATOR))
    }

    return tokens
  }

  fun inspectSymbolAt(
    document: CrDocument,
    lineIndex: Int,
    token: CrToken
  ): InspectedCallSite? {
    val symbol = token.symbolKey ?: return null
    val builtIn = CrBasicInstructionCatalog.find(symbol)
    val userRoutine = document.userRoutines[symbol.lowercase()]
    if (builtIn == null && userRoutine == null) return null

    // Gather logical line including ' _' continuations
    val logicalBuilder = StringBuilder()
    var cursorLine = lineIndex
    var firstLineOffset = token.start
    while (cursorLine < document.lines.size) {
      val raw = document.lines[cursorLine]
      val codeNoComment = stripCommentOnly(raw)
      val trimmedEnd = codeNoComment.trimEnd()
      val hasContinuation = trimmedEnd.endsWith(" _") || trimmedEnd == "_"
      val chunk = if (hasContinuation) {
        trimmedEnd.dropLast(1).trimEnd()
      } else {
        codeNoComment
      }
      if (cursorLine == lineIndex) {
        logicalBuilder.append(chunk)
      } else {
        logicalBuilder.append(' ').append(chunk.trimStart())
      }
      if (!hasContinuation) break
      cursorLine++
    }

    val fullLogical = logicalBuilder.toString()
    val sliceStart = firstLineOffset.coerceAtMost(fullLogical.length)
    val afterSymbol = fullLogical.substring(sliceStart)
    val isRoutineDeclarationLine = userRoutine != null && lineIndex == userRoutine.lineIndex
    val callSnippet = extractCallExpression(afterSymbol, symbol)
    val parsedArgs = if (isRoutineDeclarationLine) emptyList() else extractArgumentsFromCall(callSnippet)

    val params: List<CrParamDef> = when {
      builtIn != null -> builtIn.parameters
      userRoutine != null -> userRoutine.parameters.map { rawParam ->
        val cleanName = rawParam
          .replace("ByRef ", "", ignoreCase = true)
          .replace("ByVal ", "", ignoreCase = true)
          .trim()
        val parts = cleanName.split(Regex("""\s+As\s+""", RegexOption.IGNORE_CASE))
        CrParamDef(
          name = parts.firstOrNull()?.trim() ?: cleanName,
          typeOrOptions = parts.getOrNull(1)?.trim() ?: "Variant / Float",
          description = "User-defined ${if (userRoutine.isFunction) "Function" else "Subroutine"} parameter declared on line ${userRoutine.lineIndex + 1}."
        )
      }
      else -> emptyList()
    }

    val matched = params.mapIndexed { idx, paramDef ->
      InspectedArgument(
        index = idx + 1,
        paramDef = paramDef,
        passedValue = parsedArgs.getOrNull(idx)
      )
    }
    val extras = if (parsedArgs.size > params.size) {
      parsedArgs.drop(params.size)
    } else {
      emptyList()
    }

    return InspectedCallSite(
      symbolName = builtIn?.name ?: userRoutine?.name ?: symbol,
      lineIndex = lineIndex,
      rawCallText = callSnippet.trim(),
      builtInDef = builtIn,
      userRoutineDef = userRoutine,
      matchedArguments = matched,
      extraArguments = extras
    )
  }

  fun findSearchMatches(document: CrDocument, query: String): List<SearchMatch> {
    if (query.isBlank()) return emptyList()
    val matches = mutableListOf<SearchMatch>()
    val lowerQuery = query.lowercase()
    for (lineIdx in document.lines.indices) {
      val lowerLine = document.lines[lineIdx].lowercase()
      var startIndex = 0
      while (true) {
        val found = lowerLine.indexOf(lowerQuery, startIndex)
        if (found == -1) break
        matches.add(SearchMatch(lineIdx, found, found + query.length))
        startIndex = found + lowerQuery.length.coerceAtLeast(1)
      }
    }
    return matches
  }

  private fun extractCallExpression(afterSymbol: String, symbolName: String): String {
    val openIdx = afterSymbol.indexOf('(')
    // Check if there is a ':' statement separator before '(' -> space-separated call like "CallTable Hourly"
    val colonIdx = afterSymbol.indexOf(':')
    if (openIdx == -1 || (colonIdx != -1 && colonIdx < openIdx)) {
      val end = if (colonIdx != -1) colonIdx else afterSymbol.length
      return afterSymbol.substring(0, end).trim()
    }

    // Ensure only whitespace separates symbolName and '('
    val between = afterSymbol.substring(symbolName.length.coerceAtMost(afterSymbol.length), openIdx)
    if (between.isNotBlank()) {
      val end = if (colonIdx != -1) colonIdx else afterSymbol.length
      return afterSymbol.substring(0, end).trim()
    }

    var depth = 0
    var inString = false
    for (i in openIdx until afterSymbol.length) {
      val c = afterSymbol[i]
      if (c == '"') {
        inString = !inString
      } else if (!inString) {
        if (c == '(') depth++
        else if (c == ')') {
          depth--
          if (depth == 0) {
            return afterSymbol.substring(0, i + 1).trim()
          }
        }
      }
    }
    return afterSymbol.trim()
  }

  private fun extractArgumentsFromCall(callSnippet: String): List<String> {
    val openIdx = callSnippet.indexOf('(')
    if (openIdx == -1) {
      // Handle space-separated single argument like "CallTable Hourly"
      val parts = callSnippet.trim().split(Regex("""\s+"""), limit = 2)
      return if (parts.size == 2 && parts[1].isNotBlank()) listOf(parts[1].trim()) else emptyList()
    }
    val closeIdx = callSnippet.lastIndexOf(')')
    val inner = if (closeIdx > openIdx) {
      callSnippet.substring(openIdx + 1, closeIdx)
    } else {
      callSnippet.substring(openIdx + 1)
    }
    if (inner.isBlank()) return emptyList()

    val args = mutableListOf<String>()
    val current = StringBuilder()
    var depth = 0
    var inString = false
    for (i in inner.indices) {
      val c = inner[i]
      if (c == '"') {
        inString = !inString
        current.append(c)
      } else if (!inString) {
        when (c) {
          '(' -> {
            depth++
            current.append(c)
          }
          ')' -> {
            depth = (depth - 1).coerceAtLeast(0)
            current.append(c)
          }
          ',' -> {
            if (depth == 0) {
              args.add(current.toString().trim())
              current.clear()
            } else {
              current.append(c)
            }
          }
          else -> current.append(c)
        }
      } else {
        current.append(c)
      }
    }
    val last = current.toString().trim()
    if (last.isNotEmpty() || args.isNotEmpty()) {
      args.add(last)
    }
    return args
  }

  private fun closeMatchingBlock(
    stack: ArrayDeque<OpenBlock>,
    expectedType: FoldBlockType,
    endLine: Int,
    outRegions: MutableList<FoldRegion>
  ) {
    val idx = stack.indexOfLast { it.blockType == expectedType }
    if (idx == -1) return
    while (stack.size - 1 > idx) {
      stack.removeLast()
    }
    val open = stack.removeLast()
    outRegions.add(
      FoldRegion(
        startLine = open.startLine,
        endLine = endLine,
        blockType = open.blockType,
        label = open.label,
        depth = stack.size
      )
    )
  }

  private fun isWordStart(lowerStmt: String, keyword: String): Boolean {
    if (!lowerStmt.startsWith(keyword)) return false
    if (lowerStmt.length == keyword.length) return true
    val next = lowerStmt[keyword.length]
    return !next.isLetterOrDigit() && next != '_'
  }

  private fun isBlockIf(cleanStmt: String): Boolean {
    val lower = cleanStmt.lowercase()
    val thenRegex = Regex("""\bthen\b""")
    val match = thenRegex.find(lower) ?: return false
    val afterThen = cleanStmt.substring(match.range.last + 1).trim()
    // Block If has nothing after 'Then' (comments were already stripped)
    return afterThen.isEmpty()
  }

  private fun stripCommentOnly(line: String): String {
    var inString = false
    for (i in line.indices) {
      val c = line[i]
      if (c == '"') inString = !inString
      else if (c == '\'' && !inString) return line.substring(0, i)
    }
    return line
  }

  private fun stripCommentAndStrings(line: String): String = stripCommentOnly(line)

  private fun splitStatementsOutsideStrings(line: String): List<String> {
    val clean = stripCommentOnly(line)
    val result = mutableListOf<String>()
    val sb = StringBuilder()
    var inString = false
    for (c in clean) {
      if (c == '"') {
        inString = !inString
        sb.append(c)
      } else if (c == ':' && !inString) {
        result.add(sb.toString())
        sb.clear()
      } else {
        sb.append(c)
      }
    }
    if (sb.isNotEmpty()) result.add(sb.toString())
    return result
  }

  private fun extractParenContent(stmt: String): String? {
    val open = stmt.indexOf('(')
    val close = stmt.lastIndexOf(')')
    if (open == -1 || close <= open) return null
    return stmt.substring(open + 1, close).trim()
  }

  private fun extractFirstParenArg(stmt: String): String? {
    val inner = extractParenContent(stmt) ?: return null
    return inner.substringBefore(',').trim().ifEmpty { null }
  }
}
