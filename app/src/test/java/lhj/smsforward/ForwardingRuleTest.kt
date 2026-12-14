package lhj.smsforward

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardingRuleTest {

    @Test
    fun testKeywordMatching() {
        val keywords = listOf("[삼성페이]", "인증번호")
        val body1 = "[삼성페이] 10,000원 결제 완료"
        val body2 = "친구야 안녕"

        val matches1 = keywords.any { body1.contains(it, ignoreCase = true) }
        val matches2 = keywords.any { body2.contains(it, ignoreCase = true) }

        assertTrue("Should match keyword in body1", matches1)
        assertEquals("Should not match body2", false, matches2)
    }
}
