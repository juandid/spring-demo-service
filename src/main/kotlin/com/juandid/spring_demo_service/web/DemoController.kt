package com.juandid.spring_demo_service.web

import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import net.logstash.logback.argument.StructuredArguments.kv
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import kotlin.random.Random

@RestController
@RequestMapping("/api/demo")
@Tag(name = "Demo", description = "Endpoints that exist purely to generate logs and metrics to explore in Grafana/Prometheus")
class DemoController(meterRegistry: MeterRegistry) {

    private val log = LoggerFactory.getLogger(DemoController::class.java)

    private val ordersCounter = meterRegistry.counter("demo_orders_requests_total", "outcome", "found")
    private val ordersNotFoundCounter = meterRegistry.counter("demo_orders_requests_total", "outcome", "not_found")
    private val workTimer = Timer.builder("demo_work_duration_seconds")
        .description("Simulated work duration for the /work endpoint")
        .publishPercentileHistogram()
        .register(meterRegistry)

    @GetMapping("/hello")
    @Operation(summary = "Say hello", description = "Simple 200 OK that logs a greeting. Good for a first smoke test.")
    fun hello(@Parameter(description = "Name to greet") @RequestParam(defaultValue = "world") name: String): Map<String, String> {
        log.info("greeting requested", kv("name", name))
        return mapOf("message" to "Hello, $name!")
    }

    @GetMapping("/orders/{id}")
    @Operation(
        summary = "Look up an order",
        description = "Returns the order for odd ids, 404s for even ids - lets you see both 2xx and 4xx show up in metrics and logs."
    )
    fun getOrder(@Parameter(description = "Order id") @PathVariable id: Long): ResponseEntity<Any> {
        val found = id % 2 != 0L
        return if (found) {
            ordersCounter.increment()
            log.info("order found", kv("orderId", id))
            ResponseEntity.ok(mapOf("id" to id, "status" to "CONFIRMED"))
        } else {
            ordersNotFoundCounter.increment()
            log.warn("order not found", kv("orderId", id))
            ResponseEntity.notFound().build()
        }
    }

    @GetMapping("/work")
    @Operation(
        summary = "Do some simulated work",
        description = "Sleeps a random amount of time (50-800ms) and records it with a Micrometer Timer - useful for latency panels and histograms."
    )
    fun doWork(): Map<String, Any> {
        val sample = Timer.start()
        val durationMs = Random.nextLong(50, 800)
        Thread.sleep(durationMs)
        sample.stop(workTimer)
        log.info("work completed", kv("durationMs", durationMs))
        return mapOf("durationMs" to durationMs)
    }

    @GetMapping("/boom")
    @Operation(
        summary = "Throw an error",
        description = "Always throws, resulting in a 500. Use it to see error logs with a stack trace and the error rate go up in metrics."
    )
    fun boom(): Nothing {
        log.error("about to blow up on purpose")
        throw IllegalStateException("Boom! This failure was triggered on purpose via /api/demo/boom")
    }

    @GetMapping("/flaky")
    @Operation(
        summary = "Randomly succeed or fail",
        description = "Succeeds about 70% of the time, otherwise throws - call it repeatedly to generate a realistic mix of 2xx/5xx."
    )
    fun flaky(): Map<String, String> {
        if (Random.nextDouble() < 0.3) {
            log.error("flaky endpoint failed this time")
            throw RuntimeException("Flaky endpoint decided to fail")
        }
        log.info("flaky endpoint succeeded this time")
        return mapOf("status" to "OK")
    }
}
