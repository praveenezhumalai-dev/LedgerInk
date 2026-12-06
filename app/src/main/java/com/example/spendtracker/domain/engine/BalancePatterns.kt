package com.example.spendtracker.domain.engine

object BalancePatterns {
    val excluded = Regex(
        """(?i)\b(?:credit\s+card|avl\.?\s*(?:limit|lmt)|available\s+limit|credit\s+limit|outstanding|total\s+due|min(?:imum)?\s+due|emi|loan|otp|one[\s-]?time\s+password)\b"""
    )

    val balancePhrase = Regex(
        """(?i)\b(?:available\s+balance|available\s+bal|avail(?:able)?\.?\s*bal(?:ance)?|avl\.?\s*bal(?:ance)?|avbl\s+bal|clr\s+bal(?:ance)?|total\s+bal(?:ance)?|bal(?:ance)?|bal\s+is)\b\s*(?:(?:is|was)\s+)?(?:[:=\-]\s*)?(?:(?:INR|Rs\.?|₹)\s*)?([0-9][0-9,]*(?:\.\d{1,2})?)"""
    )

    val account = Regex(
        """(?i)\ba\s*/\s*c(?:\s*(?:no\.?|number))?\s*[:#-]?\s*((?:X{2,}|\*{2,})?[0-9]{3,20}|(?:X{2,}|\*{2,})[0-9]{3,20})\b"""
    )

    val alternateAccount = Regex(
        """(?i)\b(?:acc|acct|account)(?:\s*(?:no\.?|number))?\s*[:#-]?\s*((?:X{2,}|\*{2,})?[0-9]{3,20})\b"""
    )

    val promo = Regex(
        """(?i)\b(?:promotional|offer|discount|cashback|reward|shop\s+now|limited\s+time|apply\s+now)\b"""
    )
}
