package lhj.smsforward

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("[JUnit 5] SMS 키워드 매칭 및 필터링 규칙 검증")
class ForwardingRuleTest {

    @Test
    @DisplayName("[TC-RULE-01] 수신된 SMS 본문에 키워드 포함 여부 판별 검증")
    fun testKeywordMatching() {
        val keywords = listOf("[삼성페이]", "인증번호")
        val body1 = "[삼성페이] 10,000원 결제 완료"
        val body2 = "친구야 안녕"

        val matches1 = keywords.any { body1.contains(it, ignoreCase = true) }
        val matches2 = keywords.any { body2.contains(it, ignoreCase = true) }

        assertTrue(matches1, "Should match keyword in body1")
        assertEquals(false, matches2, "Should not match body2")
    }
}
