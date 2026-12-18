package com.example.crbasic.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.crbasic.model.CrToken
import com.example.crbasic.model.LoggerType
import com.example.crbasic.model.SearchMatch
import com.example.crbasic.model.TokenType
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSyntaxPalette
import com.example.ui.theme.SyntaxPalette

@Composable
fun LoggerBadge(
  loggerType: LoggerType,
  modifier: Modifier = Modifier
) {
  val syntax = LocalSyntaxPalette.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = syntax.loggerBadgeBg
  ) {
    Text(
      text = loggerType.badge,
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold
      ),
      color = syntax.loggerBadgeText,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
    )
  }
}

fun buildHighlightedLine(
  lineText: String,
  tokens: List<CrToken>,
  syntax: SyntaxPalette,
  lineMatches: List<SearchMatch>,
  activeMatch: SearchMatch?
): AnnotatedString {
  if (lineText.isEmpty()) return AnnotatedString("")

  return buildAnnotatedString {
    append(lineText)

    for (token in tokens) {
      val start = token.start.coerceIn(0, lineText.length)
      val end = token.end.coerceIn(start, lineText.length)
      if (start >= end) continue

      val color = when (token.type) {
        TokenType.KEYWORD -> syntax.keyword
        TokenType.INSTRUCTION -> syntax.instruction
        TokenType.USER_ROUTINE -> syntax.userRoutine
        TokenType.COMMENT -> syntax.comment
        TokenType.STRING -> syntax.stringLiteral
        TokenType.NUMBER -> syntax.numberLiteral
        TokenType.PREPROCESSOR -> syntax.preprocessor
        TokenType.CONSTANT -> syntax.constant
        TokenType.OPERATOR -> syntax.operator
        TokenType.PLAIN -> syntax.plainText
      }

      val isTappableSymbol = token.symbolKey != null &&
        (token.type == TokenType.INSTRUCTION || token.type == TokenType.USER_ROUTINE)

      addStyle(
        style = SpanStyle(
          color = color,
          fontWeight = when {
            token.type == TokenType.KEYWORD -> FontWeight.SemiBold
            isTappableSymbol -> FontWeight.SemiBold
            else -> FontWeight.Normal
          },
          textDecoration = if (isTappableSymbol) TextDecoration.Underline else TextDecoration.None
        ),
        start = start,
        end = end
      )
    }

    for (match in lineMatches) {
      val start = match.startColumn.coerceIn(0, lineText.length)
      val end = match.endColumn.coerceIn(start, lineText.length)
      if (start >= end) continue
      val isActive = activeMatch != null &&
        activeMatch.lineIndex == match.lineIndex &&
        activeMatch.startColumn == match.startColumn
      addStyle(
        style = SpanStyle(
          background = if (isActive) syntax.activeSearchMatchBg else syntax.searchMatchBg,
          fontWeight = if (isActive) FontWeight.Bold else null
        ),
        start = start,
        end = end
      )
    }
  }
}
