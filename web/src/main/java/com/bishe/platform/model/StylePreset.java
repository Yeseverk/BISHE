package com.bishe.platform.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class StylePreset {
    private String id;
    private String name;
    private String tone;
    private String commercialHook;
    private List<String> palette = new ArrayList<>();
    private String heroDirection;
    private String formDirection;
    private String tableDirection;
    private String chartDirection;
    private String motionDirection;
    private String status = "ACTIVE";
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTone() { return tone; }
    public void setTone(String tone) { this.tone = tone; }
    public String getCommercialHook() { return commercialHook; }
    public void setCommercialHook(String commercialHook) { this.commercialHook = commercialHook; }
    public List<String> getPalette() { return palette; }
    public void setPalette(List<String> palette) { this.palette = palette; }
    public String getHeroDirection() { return heroDirection; }
    public void setHeroDirection(String heroDirection) { this.heroDirection = heroDirection; }
    public String getFormDirection() { return formDirection; }
    public void setFormDirection(String formDirection) { this.formDirection = formDirection; }
    public String getTableDirection() { return tableDirection; }
    public void setTableDirection(String tableDirection) { this.tableDirection = tableDirection; }
    public String getChartDirection() { return chartDirection; }
    public void setChartDirection(String chartDirection) { this.chartDirection = chartDirection; }
    public String getMotionDirection() { return motionDirection; }
    public void setMotionDirection(String motionDirection) { this.motionDirection = motionDirection; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
