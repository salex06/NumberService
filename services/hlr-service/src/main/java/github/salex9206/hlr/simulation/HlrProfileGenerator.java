package github.salex9206.hlr.simulation;

import github.salex9206.hlr.entity.HlrSubscriber;
import github.salex9206.hlr.exception.UnsupportedCountryException;
import github.salex9206.hlr.simulation.reference.CityInfoStorage;
import github.salex9206.hlr.simulation.reference.CountryInfoStorage;
import github.salex9206.hlr.simulation.reference.OperatorInfoStorage;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
public class HlrProfileGenerator {

    public HlrSubscriber generate(String e164) {
        long seed = e164.hashCode();
        Random rnd = new Random(seed);

        CountryInfoStorage.CountryInfo country = CountryInfoStorage.getCountry(e164);
        if (!CountryInfoStorage.isKnown(country)) {
            throw new UnsupportedCountryException(e164);
        }

        OperatorInfoStorage.OperatorInfo operator =
                OperatorInfoStorage.randomOperator(country.countryShortName(), rnd);
        if (!operator.isKnown()) {
            throw new UnsupportedCountryException(e164);
        }

        String imsi = operator.mcc() + operator.mnc()
                + String.format("%010d", rnd.nextLong() & Long.MAX_VALUE % 10_000_000_000L);
        imsi = imsi.substring(0, 15);

        String msc = "mss-" + country.countryShortName().toLowerCase() + "-"
                + String.format("%02d", rnd.nextInt(20)) + "." + operator.domain();

        String homeCity = CityInfoStorage.randomCityInCountry(country.countryShortName(), rnd);

        return HlrSubscriber.builder()
                .e164Number(e164)
                .imsi(imsi)
                .mcc(operator.mcc())
                .mnc(operator.mnc())
                .originNetwork(operator.name())
                .currentNetwork(operator.name())
                .mscAddress(msc)
                .ported(false)
                .roaming(false)
                .homeCountry(country.countryShortName())
                .homeCity(homeCity)
                .liveStatus(HlrSubscriber.LiveStatus.LIVE)
                .location(homeCity)
                .build();
    }
}