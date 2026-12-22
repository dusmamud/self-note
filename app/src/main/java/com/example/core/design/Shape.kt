package com.example.core.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object Shapes {
    // Soft, organic, premium rounded corners
    val BubbleSelf = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    val BubbleSelfGrouped = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    
    val BubbleOther = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    val BubbleOtherGrouped = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)

    val CardRefined = RoundedCornerShape(24.dp)        // Soft, highly-rounded modern card
    val BottomSheetRefined = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val ButtonRefined = RoundedCornerShape(24.dp)        // Capsule styled buttons
    val InputRefined = RoundedCornerShape(28.dp)         // Capsule-shaped inputs
}

