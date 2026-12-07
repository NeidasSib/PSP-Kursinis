package org.neidas.triage;

import org.neidas.triage.ai.AiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableAsync;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

/** Comment-to-ticket triage service: REST API, background triage with an AI model, one database for all tenants. */
@SpringBootApplication
@EnableAsync
@EnableConfigurationProperties(AiProperties.class)
@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)
public class TriageServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TriageServiceApplication.class, args);
    }
}
