package com.zynveta

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class ZynvetaBackendApplication

fun main(args: Array<String>) {
    runApplication<ZynvetaBackendApplication>(*args)
}
