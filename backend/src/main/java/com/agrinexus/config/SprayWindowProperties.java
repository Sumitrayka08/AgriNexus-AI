package com.agrinexus.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configurable agronomic spray-window heuristics (general weather-based timing only).
 */
@Component
@ConfigurationProperties(prefix = "agrinexus.spray")
public class SprayWindowProperties {

    private int rainProbAvoidPercent = 50;
    private int rainProbCautionPercent = 25;
    private double rainMmAvoid = 1.0;
    private int washoutLookaheadHours = 6;
    private double windAvoidKmh = 15.0;
    private double windCautionKmh = 11.0;
    private double tempMaxAvoidC = 35.0;
    private double tempMinAvoidC = 10.0;
    private double humidityMinCautionPercent = 35.0;

    public int getRainProbAvoidPercent() { return rainProbAvoidPercent; }
    public void setRainProbAvoidPercent(int rainProbAvoidPercent) { this.rainProbAvoidPercent = rainProbAvoidPercent; }

    public int getRainProbCautionPercent() { return rainProbCautionPercent; }
    public void setRainProbCautionPercent(int rainProbCautionPercent) { this.rainProbCautionPercent = rainProbCautionPercent; }

    public double getRainMmAvoid() { return rainMmAvoid; }
    public void setRainMmAvoid(double rainMmAvoid) { this.rainMmAvoid = rainMmAvoid; }

    public int getWashoutLookaheadHours() { return washoutLookaheadHours; }
    public void setWashoutLookaheadHours(int washoutLookaheadHours) { this.washoutLookaheadHours = washoutLookaheadHours; }

    public double getWindAvoidKmh() { return windAvoidKmh; }
    public void setWindAvoidKmh(double windAvoidKmh) { this.windAvoidKmh = windAvoidKmh; }

    public double getWindCautionKmh() { return windCautionKmh; }
    public void setWindCautionKmh(double windCautionKmh) { this.windCautionKmh = windCautionKmh; }

    public double getTempMaxAvoidC() { return tempMaxAvoidC; }
    public void setTempMaxAvoidC(double tempMaxAvoidC) { this.tempMaxAvoidC = tempMaxAvoidC; }

    public double getTempMinAvoidC() { return tempMinAvoidC; }
    public void setTempMinAvoidC(double tempMinAvoidC) { this.tempMinAvoidC = tempMinAvoidC; }

    public double getHumidityMinCautionPercent() { return humidityMinCautionPercent; }
    public void setHumidityMinCautionPercent(double humidityMinCautionPercent) { this.humidityMinCautionPercent = humidityMinCautionPercent; }
}
