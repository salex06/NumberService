package github.salex9206.hlr.simulation.reference;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class OperatorInfoStorage {

    public record OperatorInfo(String name, String mnc, String mcc,
                               String country, String domain) {
        public boolean isKnown() { return !"UNKNOWN".equals(name); }
    }

    public static final OperatorInfo UNKNOWN =
            new OperatorInfo("UNKNOWN", null, null, null, null);

    private OperatorInfoStorage() {}

    public static OperatorInfo randomOperator(String countryCode, Random rnd) {
        var ops = data.get(countryCode);
        if (ops == null || ops.isEmpty()) return UNKNOWN;
        return ops.get(rnd.nextInt(ops.size()));
    }

    /**
     * Случайный оператор из той же страны, отличный от currentName.
     * Принимает country явно: "MTS" есть в RU и BY; "Vodafone" — в 6 странах.
     */
    public static OperatorInfo randomOperatorSameCountry(String country, String currentName, Random rnd) {
        var ops = data.get(country);
        if (ops == null || ops.size() <= 1) return UNKNOWN;
        OperatorInfo candidate;
        int guard = 0;
        do {
            candidate = ops.get(rnd.nextInt(ops.size()));
        } while (candidate.name().equals(currentName) && ++guard < 20);
        return candidate.name().equals(currentName) ? UNKNOWN : candidate;
    }

    private static final Map<String, List<OperatorInfo>> data;

    static {
        Map<String, List<OperatorInfo>> m = new LinkedHashMap<>();
        m.put("RU", List.of(
                new OperatorInfo("MTS", "01", "250", "RU", "mts.ru"),
                new OperatorInfo("MegaFon", "02", "250", "RU", "megafon.ru"),
                new OperatorInfo("Beeline", "99", "250", "RU", "beeline.ru"),
                new OperatorInfo("T2", "20", "250", "RU", "t2.ru"),
                new OperatorInfo("Yota", "11", "250", "RU", "yota.ru")
        ));
        m.put("US", List.of(
                new OperatorInfo("Verizon", "010", "310", "US", "verizon.com"),
                new OperatorInfo("AT&T", "016", "310", "US", "att.com"),
                new OperatorInfo("T-Mobile", "120", "310", "US", "t-mobile.com")
        ));
        m.put("BY", List.of(
                new OperatorInfo("A1", "01", "257", "BY", "a1.by"),
                new OperatorInfo("MTS", "02", "257", "BY", "mts.by"),
                new OperatorInfo("life:)", "04", "257", "BY", "life.com.by")
        ));
        m.put("GE", List.of(
                new OperatorInfo("Geocell", "01", "282", "GE", "geocell.ge"),
                new OperatorInfo("Magti", "02", "282", "GE", "magticom.ge"),
                new OperatorInfo("Cellfie", "04", "282", "GE", "cellfie.ge")
        ));
        m.put("DE", List.of(
                new OperatorInfo("Telekom", "01", "262", "DE", "telekom.de"),
                new OperatorInfo("Vodafone", "02", "262", "DE", "vodafone.de"),
                new OperatorInfo("O2", "03", "262", "DE", "o2online.de")
        ));
        m.put("FR", List.of(
                new OperatorInfo("Orange", "01", "208", "FR", "orange.fr"),
                new OperatorInfo("SFR", "09", "208", "FR", "sfr.fr"),
                new OperatorInfo("Bouygues", "21", "208", "FR", "bouyguestelecom.fr")
        ));
        m.put("IT", List.of(
                new OperatorInfo("TIM", "01", "222", "IT", "tim.it"),
                new OperatorInfo("Vodafone", "10", "222", "IT", "vodafone.it"),
                new OperatorInfo("Wind Tre", "88", "222", "IT", "windtre.it")
        ));
        m.put("ES", List.of(
                new OperatorInfo("Vodafone", "01", "214", "ES", "vodafone.es"),
                new OperatorInfo("Orange", "03", "214", "ES", "orange.es"),
                new OperatorInfo("Movistar", "07", "214", "ES", "movistar.es")
        ));
        m.put("JP", List.of(
                new OperatorInfo("NTT docomo", "10", "440", "JP", "docomo.ne.jp"),
                new OperatorInfo("au (KDDI)", "51", "440", "JP", "au.com"),
                new OperatorInfo("SoftBank", "20", "440", "JP", "softbank.jp")
        ));
        m.put("CN", List.of(
                new OperatorInfo("China Mobile", "00", "460", "CN", "10086.cn"),
                new OperatorInfo("China Unicom", "01", "460", "CN", "10010.com"),
                new OperatorInfo("China Telecom", "03", "460", "CN", "189.cn")
        ));
        m.put("BR", List.of(
                new OperatorInfo("Vivo", "06", "724", "BR", "vivo.com.br"),
                new OperatorInfo("Claro", "05", "724", "BR", "claro.com.br"),
                new OperatorInfo("TIM", "02", "724", "BR", "tim.com.br")
        ));
        m.put("IN", List.of(
                new OperatorInfo("Reliance Jio", "840", "405", "IN", "jio.com"),
                new OperatorInfo("Airtel", "10", "404", "IN", "airtel.in"),
                new OperatorInfo("Vi", "20", "404", "IN", "myvi.in")
        ));
        m.put("AU", List.of(
                new OperatorInfo("Telstra", "01", "505", "AU", "telstra.com.au"),
                new OperatorInfo("Optus", "02", "505", "AU", "optus.com.au"),
                new OperatorInfo("Vodafone", "03", "505", "AU", "vodafone.com.au")
        ));
        m.put("KR", List.of(
                new OperatorInfo("SK Telecom", "05", "450", "KR", "sktelecom.com"),
                new OperatorInfo("KT", "08", "450", "KR", "kt.com"),
                new OperatorInfo("LG U+", "06", "450", "KR", "uplus.co.kr")
        ));
        m.put("MX", List.of(
                new OperatorInfo("Telcel", "020", "334", "MX", "telcel.com"),
                new OperatorInfo("AT&T", "070", "334", "MX", "att.com.mx"),
                new OperatorInfo("Movistar", "030", "334", "MX", "movistar.com.mx")
        ));
        m.put("TR", List.of(
                new OperatorInfo("Turkcell", "01", "286", "TR", "turkcell.com.tr"),
                new OperatorInfo("Vodafone", "02", "286", "TR", "vodafone.com.tr"),
                new OperatorInfo("Türk Telekom", "03", "286", "TR","turktellekom.com.tr")
        ));
        m.put("EG", List.of(
                new OperatorInfo("Orange", "01", "602", "EG", "orange.eg"),
                new OperatorInfo("Vodafone", "02", "602", "EG", "vodafone.com.eg"),
                new OperatorInfo("Etisalat", "03", "602", "EG", "etisalat.eg")
        ));
        m.put("ZA", List.of(
                new OperatorInfo("Vodacom", "01", "655", "ZA", "vodacom.co.za"),
                new OperatorInfo("MTN", "10", "655", "ZA", "mtn.co.za"),
                new OperatorInfo("Telkom", "02", "655", "ZA", "telkom.co.za")
        ));
        data = Collections.unmodifiableMap(m);
    }
}