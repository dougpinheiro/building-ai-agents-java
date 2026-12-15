# Appendix A code: Java 21, Maven and Spring Boot refresher

- Orders: records, enums, Optional, streams, switch expressions,
  text blocks
- Replies: sealed interface, pattern matching, var,
  try-with-resources, virtual threads
- ShopProperties, LateCheck, RefresherApp: @ConfigurationProperties
  with validation, a @Service, constructor injection, @Bean
- RefresherTest: 5 tests, no network

    mvn test
    mvn package && java -jar target/refresher-1.0.0.jar
    ACME_SHOP_NAME="Acme Lisboa" java -jar target/refresher-1.0.0.jar
