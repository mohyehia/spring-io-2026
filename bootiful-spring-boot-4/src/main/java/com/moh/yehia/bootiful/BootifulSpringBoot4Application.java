package com.moh.yehia.bootiful;

import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.BeanRegistrar;
import org.springframework.beans.factory.BeanRegistry;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.http.MediaType;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authorization.EnableMultiFactorAuthentication;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.registry.ImportHttpServices;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.security.core.userdetails.User.withUsername;

//@Import(MyBeanRegistrar.class)
@EnableResilientMethods
@SpringBootApplication
@ImportHttpServices(CatFactsClient.class)
public class BootifulSpringBoot4Application {

    public static void main(String[] args) {
        SpringApplication.run(BootifulSpringBoot4Application.class, args);
    }

}

// this annotation enables multifactor authentication using the provided authorities
@EnableMultiFactorAuthentication(authorities = {
        FactorGrantedAuthority.PASSWORD_AUTHORITY,
        FactorGrantedAuthority.OTT_AUTHORITY
})
@Configuration
class SecurityConfig {
    @Bean
    InMemoryUserDetailsManager inMemoryUserDetailsManager() {
        return new InMemoryUserDetailsManager(
                withUsername("user")
                        .password("{noop}password")
                        .roles("USER")
                        .build(),
                withUsername("admin")
                        .password("{noop}password")
                        .roles("USER", "ADMIN")
                        .build()
        );
    }

    @Bean
    Customizer<HttpSecurity> httpSecurityCustomizer() {
        return http -> http
                .webAuthn(httpSecurityWebAuthnConfigurer -> httpSecurityWebAuthnConfigurer.allowedOrigins("http://localhost:8081")
                        .rpName("Bootiful Spring Boot")
                        .rpId("localhost")
                )
                .oneTimeTokenLogin(oneTimeTokenLoginConfigurer -> oneTimeTokenLoginConfigurer.tokenGenerationSuccessHandler(
                        (request, response, oneTimeToken) -> {
                            response.getWriter().println("One-time token generated successfully!");
                            IO.println("Generated one-time token: " + oneTimeToken.getTokenValue());
                            response.sendRedirect("/dogs");
                            response.setContentType(MediaType.TEXT_PLAIN_VALUE);
                            IO.println("please go to http://localhost:8081/login/ott?token=" + oneTimeToken.getTokenValue());
                        }
                ));
    }
}

@Controller
@ResponseBody
class SecuredController {
    @GetMapping("/user")
    Map<String, String> getUSer(Principal principal) {
        return Map.of("username", principal.getName());
    }
}


interface CatFactsClient {

    @GetExchange("https://catfacts.net/api")
    CatFacts facts();
}

//@Component
//class CatFactsClient {
//    private final RestClient restClient;
//
//    CatFactsClient(RestClient.Builder restClient) {
//        this.restClient = restClient.build();
//    }
//
//    CatFacts getCatFacts() {
//        return restClient.get()
//                .uri("https://catfacts.net/api")
//                .retrieve()
//                .body(CatFacts.class);
//    }
//
//}

record CatFacts(List<CatFact> facts) {
}

record CatFact(String fact) {
}

@Controller
@ResponseBody
class CatController {
    private final AtomicInteger atomicInteger = new AtomicInteger(0);
    private final CatFactsClient catFactsClient;

    CatController(CatFactsClient catFactsClient) {
        this.catFactsClient = catFactsClient;
    }

    @ConcurrencyLimit(10)
    @Retryable(maxRetries = 5, includes = IllegalStateException.class)
    @GetMapping("/cat-facts")
    CatFacts getCatFacts() {
        if (atomicInteger.incrementAndGet() < 5) {
            IO.println("OOPS!");
            throw new IllegalStateException("Simulated failure");
        }
        IO.println("Success!");
        return catFactsClient.facts();
    }
}

interface DogRepository extends ListCrudRepository<Dog, Integer> {
}

@Table("dogs")
record Dog(@Id int id, String name, String owner, String description) {
}

@Controller
@ResponseBody
class DogController {
    private final DogRepository dogRepository;

    DogController(DogRepository dogRepository) {
        this.dogRepository = dogRepository;
    }

    @GetMapping(value = "/dogs", version = "1.0")
    List<Dog> findAll() {
        return dogRepository.findAll();
    }

    @GetMapping(value = "/dogs", version = "1.1")
    List<Map<String, Object>> findAllV1() {
        return dogRepository.findAll()
                .stream()
                .map(dog -> Map.<String, Object>of(
                        "id", dog.id(),
                        "name", dog.name(),
                        "owner", dog.owner()
                )).toList();
    }

}


// dynamic bean registering
class MyBeanRegistrar implements BeanRegistrar {

    @Override
    public void register(@NonNull BeanRegistry registry, @NonNull Environment env) {
        for (int i = 0; i < 5; i++) {
            var msg = "hello from #" + i + " constructor!";
            registry.registerBean(MyRunner.class, myRunnerSpec -> myRunnerSpec.supplier(_ -> new MyRunner(msg)));
        }
    }
}

//@Component
class MyRunner implements ApplicationRunner {
    private final String message;

    MyRunner(String message) {
        this.message = message;
    }

    MyRunner() {
        this("Hello from default constructor!");
    }

    @Override
    public void run(@NonNull ApplicationArguments args) throws Exception {
        IO.println(message);
    }
}