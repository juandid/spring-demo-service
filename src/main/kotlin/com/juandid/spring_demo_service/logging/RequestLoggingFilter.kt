package com.juandid.spring_demo_service.logging

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import net.logstash.logback.argument.StructuredArguments.kv
import org.slf4j.LoggerFactory
import org.slf4j.MDC
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

/**
 * Tags every request with a traceId in the MDC so it shows up on every
 * structured log line emitted while handling it, and emits a start/end
 * log line per request with method, path, status and duration.
 */
@Component
class RequestLoggingFilter : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(RequestLoggingFilter::class.java)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val traceId = UUID.randomUUID().toString().substring(0, 8)
        val startedAt = System.currentTimeMillis()

        MDC.put("traceId", traceId)
        MDC.put("requestMethod", request.method)
        MDC.put("requestPath", request.requestURI)
        try {
            log.info("request started")
            filterChain.doFilter(request, response)
        } finally {
            val durationMs = System.currentTimeMillis() - startedAt
            log.info(
                "request completed",
                kv("status", response.status),
                kv("durationMs", durationMs),
            )
            MDC.clear()
        }
    }
}
