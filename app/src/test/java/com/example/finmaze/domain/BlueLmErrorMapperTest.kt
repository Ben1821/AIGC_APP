package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlueLmErrorMapperTest {

    @Test
    fun `code 1001 maps to ParamError`() {
        assertEquals(BlueLmException.ParamError, BlueLmErrorMapper.mapCode(1001, "param can't be empty", 200))
    }

    @Test
    fun `code 1007 maps to ContentBlocked`() {
        assertEquals(BlueLmException.ContentBlocked, BlueLmErrorMapper.mapCode(1007, null, 200))
    }

    @Test
    fun `code 30001 with rate limit message maps to RateLimited`() {
        assertEquals(
            BlueLmException.RateLimited,
            BlueLmErrorMapper.mapCode(30001, "hit model rate limit", 200)
        )
    }

    @Test
    fun `code 30001 with permission message maps to NoPermission`() {
        assertEquals(
            BlueLmException.NoPermission,
            BlueLmErrorMapper.mapCode(30001, "no model access permission", 200)
        )
    }

    @Test
    fun `code 2003 maps to QuotaExceeded`() {
        assertEquals(BlueLmException.QuotaExceeded, BlueLmErrorMapper.mapCode(2003, null, 200))
    }

    @Test
    fun `http 429 with no body code maps to RateLimited`() {
        assertEquals(BlueLmException.RateLimited, BlueLmErrorMapper.mapCode(null, null, 429))
    }

    @Test
    fun `no code and http 200 means no error`() {
        assertNull(BlueLmErrorMapper.mapCode(null, null, 200))
    }

    @Test
    fun `unrecognized code maps to Unknown`() {
        assertEquals(BlueLmException.Unknown, BlueLmErrorMapper.mapCode(9999, "??", 200))
    }
}
