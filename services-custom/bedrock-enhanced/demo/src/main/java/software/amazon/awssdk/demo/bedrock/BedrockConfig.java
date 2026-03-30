package software.amazon.awssdk.demo.bedrock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.bedrock.BedrockEnhancedClient;
import software.amazon.awssdk.enhanced.bedrock.PricingProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;

@Configuration
public class BedrockConfig {

    @Bean
    public BedrockRuntimeClient bedrockRuntimeClient() {
        return BedrockRuntimeClient.builder()
                .region(Region.US_EAST_1)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }

    @Bean
    public BedrockEnhancedClient bedrockEnhancedClient(BedrockRuntimeClient runtimeClient) {
        return BedrockEnhancedClient.builder()
                .bedrockRuntimeClient(runtimeClient)
                .pricingProvider(PricingProvider.builtIn())
                .build();
    }
}
