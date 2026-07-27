package com.zuzex.projects

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan
@SpringBootApplication
class ProjectsApplication

fun main(args: Array<String>) {
    runApplication<ProjectsApplication>(*args)
}
