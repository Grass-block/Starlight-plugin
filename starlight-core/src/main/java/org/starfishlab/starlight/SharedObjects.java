package org.starfishlab.starlight;

import com.google.gson.Gson;
import com.google.gson.JsonParser;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Random;

public interface SharedObjects {
    DecimalFormat NUMBER_FORMAT = new DecimalFormat("#.###");
    SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    SimpleDateFormat DAY_FORMAT = new SimpleDateFormat("yyyy-MM-dd");
    SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm:ss");

    Random RANDOM = new Random();
    JsonParser JSON_PARSER = new JsonParser();
    Gson GSON = new Gson();
}
