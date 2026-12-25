package ir.mmd.androiddev.stqa.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight

/** The Material type scale, with heavier emphasized styles. */
internal val AppTypography = Typography().run {
	copy(
		displayLargeEmphasized = displayLargeEmphasized.copy(fontWeight = FontWeight.ExtraBold),
		headlineSmallEmphasized = headlineSmallEmphasized.copy(fontWeight = FontWeight.Bold),
		titleLargeEmphasized = titleLargeEmphasized.copy(fontWeight = FontWeight.Bold),
		titleMediumEmphasized = titleMediumEmphasized.copy(fontWeight = FontWeight.Bold)
	)
}
