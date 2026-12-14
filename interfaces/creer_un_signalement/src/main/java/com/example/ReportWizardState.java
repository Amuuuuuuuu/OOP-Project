package com.example;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ReportWizardState {

    public enum AuthMode { ANONYMOUS, CITIZEN }
    public enum SubmitOutcome { SUCCESS, ERROR }

    public AuthMode authMode = AuthMode.ANONYMOUS;
    public SubmitOutcome simulatedOutcome = SubmitOutcome.SUCCESS;
    public String idOperation = UUID.randomUUID().toString();

    public String titre = "";
    public String description = "";
    public String category = "";

    public String latitude = "";
    public String longitude = "";
    public String address = "";
    public String zone = "";

    public final Map<String, String> dynamicAnswers = new LinkedHashMap<>();
    public final List<PhotoAttachment> photos = new ArrayList<>();

    public record PhotoAttachment(String name, String sizeLabel, boolean isDemo) {}

    public void reset() {
        idOperation = UUID.randomUUID().toString();
        titre = "";
        description = "";
        category = "";
        latitude = "";
        longitude = "";
        address = "";
        zone = "";
        dynamicAnswers.clear();
        photos.clear();
    }
}