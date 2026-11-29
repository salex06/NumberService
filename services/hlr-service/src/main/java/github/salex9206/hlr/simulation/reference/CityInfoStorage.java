package github.salex9206.hlr.simulation.reference;

import java.util.List;
import java.util.Map;
import java.util.Random;

public final class CityInfoStorage {

    private CityInfoStorage() {}

    public static String randomCityInCountry(String countryShortName, Random rnd) {
        var cities = citiesByCountry.get(countryShortName);
        if (cities == null || cities.isEmpty()) return "UNKNOWN";
        return cities.get(rnd.nextInt(cities.size()));
    }

    private static final Map<String, List<String>> citiesByCountry = Map.ofEntries(
            Map.entry("RU", List.of("Moscow", "St. Petersburg", "Kazan", "Novosibirsk",
                    "Yekaterinburg", "Nizhny Novgorod", "Samara", "Omsk")),
            Map.entry("US", List.of("Washington, D.C.", "New York", "Los Angeles", "San Francisco")),
            Map.entry("BY", List.of("Minsk", "Gomel", "Mogilev", "Vitebsk")),
            Map.entry("GE", List.of("Tbilisi", "Batumi", "Kutaisi", "Rustavi")),
            Map.entry("DE", List.of("Berlin", "Munich", "Hamburg", "Cologne")),
            Map.entry("FR", List.of("Paris", "Marseille", "Lyon", "Toulouse")),
            Map.entry("IT", List.of("Rome", "Milan", "Naples", "Turin")),
            Map.entry("ES", List.of("Madrid", "Barcelona", "Valencia", "Seville")),
            Map.entry("JP", List.of("Tokyo", "Osaka", "Kyoto", "Nagoya")),
            Map.entry("CN", List.of("Beijing", "Shanghai", "Guangzhou", "Shenzhen")),
            Map.entry("BR", List.of("Brasilia", "Sao Paulo", "Rio de Janeiro", "Salvador")),
            Map.entry("IN", List.of("New Delhi", "Mumbai", "Bangalore", "Chennai")),
            Map.entry("AU", List.of("Canberra", "Sydney", "Melbourne", "Brisbane")),
            Map.entry("KR", List.of("Seoul", "Busan", "Incheon", "Daegu")),
            Map.entry("MX", List.of("Mexico City", "Guadalajara", "Monterrey", "Puebla")),
            Map.entry("TR", List.of("Ankara", "Istanbul", "Izmir", "Antalya")),
            Map.entry("EG", List.of("Cairo", "Alexandria", "Giza", "Luxor")),
            Map.entry("ZA", List.of("Pretoria", "Johannesburg", "Cape Town", "Durban"))
    );
}