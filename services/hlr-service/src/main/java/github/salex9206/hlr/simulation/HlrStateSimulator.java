package github.salex9206.hlr.simulation;

import github.salex9206.hlr.config.SimulationProperties;
import github.salex9206.hlr.entity.HlrSubscriber;
import github.salex9206.hlr.simulation.reference.CityInfoStorage;
import github.salex9206.hlr.simulation.reference.CountryInfoStorage;
import github.salex9206.hlr.simulation.reference.OperatorInfoStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Random;

import static github.salex9206.hlr.entity.HlrSubscriber.LiveStatus.ABSENT;
import static github.salex9206.hlr.entity.HlrSubscriber.LiveStatus.LIVE;

@Component
@RequiredArgsConstructor
public class HlrStateSimulator {

    private final SimulationProperties props;
    private final Random random;

    public boolean applyChanges(HlrSubscriber s) {
        if (!props.isEnabled() || props.isPaused()) return false;

        boolean changed = false;

        // --- Роуминг ---
        if (!s.isRoaming()) {
            if (random.nextDouble() < props.getRoamingStartChance()) {
                var roamingCountry = CountryInfoStorage
                        .getCountryExcept(s.getHomeCountry(), random);
                if (CountryInfoStorage.isKnown(roamingCountry)) {
                    var op = OperatorInfoStorage
                            .randomOperator(roamingCountry.countryShortName(), random);
                    if (op.isKnown()) {
                        s.setRoaming(true);
                        s.setRoamingCountry(roamingCountry.countryShortName());
                        s.setCurrentNetwork(op.name());
                        s.setLocation(CityInfoStorage
                                .randomCityInCountry(roamingCountry.countryShortName(), random));
                        changed = true;
                    }
                }
            }
        } else if (random.nextDouble() < props.getRoamingEndChance()) {
            s.setRoaming(false);
            s.setRoamingCountry(null);
            s.setCurrentNetwork(s.getOriginNetwork());
            s.setLocation(s.getHomeCity());
            changed = true;
        }

        // --- Live status ---
        if (s.getLiveStatus() == LIVE) {
            if (random.nextDouble() < props.getAbsentChance()) {
                s.setLiveStatus(ABSENT);
                changed = true;
            }
        } else if (s.getLiveStatus() == ABSENT) {
            if (random.nextDouble() < props.getRecoverChance()) {
                s.setLiveStatus(LIVE);
                changed = true;
            }
        }

        // --- Porting (MNP), не в роуминге ---
        if (!s.isRoaming() && random.nextDouble() < props.getPortingChance()) {
            var next = OperatorInfoStorage.randomOperatorSameCountry(
                    s.getHomeCountry(), s.getCurrentNetwork(), random);
            if (next.isKnown()) {
                s.setCurrentNetwork(next.name());
                s.setPorted(true);
                changed = true;
            }
        }

        return changed;
    }
}