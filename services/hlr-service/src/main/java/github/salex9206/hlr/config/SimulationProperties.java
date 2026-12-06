package github.salex9206.hlr.config;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Configuration
@ConfigurationProperties(prefix = "hlr.simulation")
public class SimulationProperties {
    private boolean enabled;
    private boolean paused;
    private int seed;
    private double roamingStartChance;
    private double roamingEndChance;
    private double absentChance;
    private double recoverChance;
    private double portingChance;
    private double locationChangeChance;
}
