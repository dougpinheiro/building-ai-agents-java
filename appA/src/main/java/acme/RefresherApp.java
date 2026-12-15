package acme;

import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

// region:app
@SpringBootApplication        // scan this package for beans
@ConfigurationPropertiesScan  // and for @ConfigurationProperties
public class RefresherApp {

    public static void main(String[] args) {
        SpringApplication.run(RefresherApp.class, args);
    }

    /** A bean made by a method; runs once after start-up. */
    @Bean
    CommandLineRunner hello(ShopProperties shop, LateCheck check) {
        return args -> {
            System.out.println("Shop: " + shop.name());
            var o = Orders.find("5100").orElseThrow();
            System.out.println("5100 late? " + check.late(
                    o.expected(), LocalDate.of(2026, 12, 11)));
            System.out.println(Orders.describe(o));
        };
    }
}
// endregion:app
