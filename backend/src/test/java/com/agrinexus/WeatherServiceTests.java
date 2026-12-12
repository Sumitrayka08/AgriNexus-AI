package com.agrinexus;

import com.agrinexus.dto.CropRecommendationRequest;
import com.agrinexus.dto.CropRecommendationResponse;
import com.agrinexus.dto.IrrigationAdviceResponse;
import com.agrinexus.dto.WeatherResponse;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.CropRecommendationRepository;
import com.agrinexus.repository.IrrigationInformationRepository;
import com.agrinexus.service.*;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WeatherServiceTests {

    @Test
    void geocodesLocationFetchesForecastAndFeedsWeatherIntoRecommendationAndIrrigation() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/search", exchange -> {
            byte[] body = """
                    {"results":[{"latitude":18.5204,"longitude":73.8567,"name":"Pune"}]}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/v1/forecast", exchange -> {
            byte[] body = """
                    {
                      "current":{"temperature_2m":29.5,"relative_humidity_2m":86,"precipitation":12.0,"wind_speed_10m":14.2,"weather_code":63},
                      "daily":{
                        "time":["2026-12-12","2026-12-13","2026-12-14","2026-12-15","2026-12-16","2026-12-17","2026-12-18"],
                        "weather_code":[63,61,80,3,1,0,2],
                        "temperature_2m_max":[30.0,29.0,28.5,31.0,32.0,32.5,31.0],
                        "temperature_2m_min":[22.0,21.5,21.0,22.0,22.5,23.0,22.0],
                        "precipitation_sum":[18.0,14.0,10.0,3.0,0.0,0.0,1.0],
                        "precipitation_probability_max":[90,85,75,30,10,5,15]
                      }
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            OpenMeteoClient client = new OpenMeteoClient(RestClient.builder(), baseUrl, baseUrl);
            FarmService farmService = mock(FarmService.class);
            User farmer = new User("Weather Farmer", "wf@test.com", "pw", Role.FARMER);
            farmer.setId(1L);
            Farm farm = new Farm("Sahyadri Plot", "Pune", 4.0, "Loamy", "Drip Irrigation", farmer);
            farm.setId(10L);
            when(farmService.getFarmByIdAndUser(10L, farmer)).thenReturn(farm);
            when(farmService.updateCoordinates(any(Farm.class), any(Double.class), any(Double.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            WeatherService weatherService = new WeatherService(client, farmService);
            WeatherResponse weather = weatherService.getWeatherForFarm(farm);

            assertFalse(weather.isFallbackUsed());
            assertEquals("OPEN_METEO", weather.getSource());
            assertEquals(18.5204, weather.getLatitude());
            assertEquals(7, weather.getDailyForecast().size());

            // Verify recommendation shifts from Wheat/Cotton/Millet to Rice due to forecasted heavy rain + high humidity
            CropRecommendationRepository recRepo = mock(CropRecommendationRepository.class);
            when(recRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
            CropRecommendationService recService = new CropRecommendationService(
                    recRepo, new AgronomicRuleEngine(), farmService, weatherService
            );

            CropRecommendationRequest recReq = new CropRecommendationRequest();
            recReq.setSoilType("Loamy");
            recReq.setPh(6.5);
            recReq.setNitrogen(80.0);
            recReq.setPhosphorus(45.0);
            recReq.setPotassium(45.0);
            recReq.setTemperature(23.0);
            recReq.setHumidity(60.0);
            recReq.setRainfall(75.0);
            recReq.setFarmId(10L);
            recReq.setUseLiveWeather(true);

            CropRecommendationResponse recResp = recService.processRecommendation(farmer, recReq);
            assertTrue(Boolean.TRUE.equals(recResp.getWeatherApplied()));
            assertEquals("Rice", recResp.getRecommendedCrop());
            assertNotNull(recResp.getWeatherAdjustmentNote());
            assertTrue(recResp.getWeatherAdjustmentNote().contains("shifted"));

            // Verify irrigation advice recommends skipping irrigation when 3-day rain is heavy (42mm)
            IrrigationInformationRepository irrRepo = mock(IrrigationInformationRepository.class);
            when(irrRepo.findByFarmId(10L)).thenReturn(List.of());
            IrrigationService irrigationService = new IrrigationService(irrRepo, farmService, weatherService);
            IrrigationAdviceResponse advice = irrigationService.getIrrigationAdvice(10L, farmer);
            assertFalse(advice.isIrrigationNeededToday());
            assertEquals(42.0, advice.getThreeDayRainMm());
            assertTrue(advice.getWeatherImpactReason().contains("42.0 mm"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void returnsGracefulFallbackWhenWeatherApiIsDown() {
        String unreachableUrl = "http://127.0.0.1:1";
        OpenMeteoClient client = new OpenMeteoClient(RestClient.builder(), unreachableUrl, unreachableUrl);
        FarmService farmService = mock(FarmService.class);
        User farmer = new User("Offline Farmer", "off@test.com", "pw", Role.FARMER);
        Farm farm = new Farm("Valley Plot", "Nashik", 2.0, "Clay", "Flood", farmer);
        farm.setId(22L);

        WeatherService weatherService = new WeatherService(client, farmService);
        WeatherResponse fallback = weatherService.getWeatherForFarm(farm);

        assertTrue(fallback.isFallbackUsed());
        assertEquals("FALLBACK_ADVISORY", fallback.getSource());
        assertEquals(7, fallback.getDailyForecast().size());
        assertNotNull(fallback.getCurrent());
    }
}
