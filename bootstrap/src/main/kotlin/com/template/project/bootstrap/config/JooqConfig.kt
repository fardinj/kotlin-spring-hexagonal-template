package com.template.project.bootstrap.config

import org.jooq.SQLDialect
import org.jooq.conf.Settings
import org.springframework.boot.autoconfigure.jooq.DefaultConfigurationCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class JooqConfig {

    @Bean
    fun jooqConfigurationCustomizer(): DefaultConfigurationCustomizer =
        DefaultConfigurationCustomizer { config ->
            config.set(SQLDialect.POSTGRES)
            config.set(Settings().withRenderQuotedNames(org.jooq.conf.RenderQuotedNames.NEVER))
        }
}
