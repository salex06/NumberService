package github.salex9206.hlr.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Random;

@Configuration
public class SimulationConfig {
    @Bean
    public Random simulationRandom(SimulationProperties props) {
        return props.getSeed() >= 0 ? new Random(props.getSeed()) : new Random();
    }
}
