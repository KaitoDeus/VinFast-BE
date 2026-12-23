package com.vinfast.common.config;

import com.vinfast.domain.user.Role;
import com.vinfast.domain.vehicle.Vehicle;


import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

        @Bean
        public OpenAPI vinFastOpenAPI() {
                return new OpenAPI()
                                .info(new Info()
                                                .title("VinFast API")
                                                .description(
                                                                "### Authenticate with Swagger\n" +
                                                                                "To test the APIs, use the **Authorize** button and sign in with one of the following accounts:\n"
                                                                                +
                                                                                "- **Admin**: `admin` / `password123` (Access to all endpoints)\n"
                                                                                +
                                                                                "- **SC Staff**: `scstaff` / `password123` (Access to Service Center /sc endpoints)\n"
                                                                                +
                                                                                "- **SC Technician**: `sctech` / `password123` (Access to Service Center /sc endpoints)\n"
                                                                                +
                                                                                "- **EVM Staff**: `evmstaff` / `password123` (Access to Manufacturer /evm endpoints)\n\n"
                                                                                +
                                                                                "Comprehensive API documentation for the VinFast Backend System.")
                                                .version("1.3.0")
                                                .contact(new Contact()
                                                                .name("VinFast Support")
                                                                .email("support@vinfast-ev.com")
                                                                .url("https://vinfast-ev.com"))
                                                .license(new License()
                                                                .name("Apache 2.0")
                                                                .url("http://springdoc.org")))
                                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                                .components(new io.swagger.v3.oas.models.Components()
                                                .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                                                .name("bearerAuth")
                                                                .type(SecurityScheme.Type.HTTP)
                                                                .scheme("bearer")
                                                                .bearerFormat("JWT")));
        }

        @Bean
        public GroupedOpenApi fullApi() {
                return GroupedOpenApi.builder()
                                .group("0-Full-Documentation")
                                .pathsToMatch("/**")
                                .build();
        }

        @Bean
        public GroupedOpenApi scStaffApi() {
                return GroupedOpenApi.builder()
                                .group("1-Service-Center-Operations")
                                .pathsToMatch("/api/v1/sc/**")
                                .addOpenApiCustomizer(openApi -> openApi.getInfo()
                                                .setDescription("Required Roles: `SC_STAFF`, `SC_TECHNICIAN`, `ADMIN`"))
                                .build();
        }

        @Bean
        public GroupedOpenApi evmStaffApi() {
                return GroupedOpenApi.builder()
                                .group("2-Manufacturer-Operations")
                                .pathsToMatch("/api/v1/evm/**")
                                .addOpenApiCustomizer(openApi -> openApi.getInfo()
                                                .setDescription("Required Roles: `EVM_STAFF`, `ADMIN`"))
                                .build();
        }

        @Bean
        public GroupedOpenApi adminApi() {
                return GroupedOpenApi.builder()
                                .group("3-Admin-Operations")
                                .pathsToMatch("/api/v1/admin/**")
                                .addOpenApiCustomizer(
                                                openApi -> openApi.getInfo().setDescription("Required Role: `ADMIN`"))
                                .build();
        }
}


