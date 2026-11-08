package com.doan.studyy.core.navigation;

//reading the file stream from assets
import android.content.Context;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

//parse json
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public final class ScreenRegistry {
    //define class spec
    public static final class spec {
        public final String id;
        public final String name;
        public final int module;
        public final String layout;
        public final String background;
        public final String kind;
        public final List<route> routes;
        public final boolean primary;
        public final int designWidth;
        public final int designHeight;

        public spec(String id, String name, int module, String layout, String background, String kind, List<route> routes, boolean primary, int designWidth, int designHeight) {
            this.id = id;
            this.name = name;
            this.module = module;
            this.layout = layout;
            this.background = background;
            this.kind = kind;
            this.routes = routes;
            this.primary = primary;
            this.designWidth = designWidth;
            this.designHeight = designHeight;
        }
    }

    //define class route
    public static final class route {
        public final String view;
        public final String target;
        public final String action;
        public final String label;

        public route(String view, String target, String action, String label) {
            this.view = view;
            this.target = target;
            this.action = action;
            this.label = label;
        }
    }

    private static final List<spec> specs = new ArrayList<>();
    private static final List<route> routes = new ArrayList<>();
    private static final Map<String, spec> specMap = new HashMap<>();

    public ScreenRegistry() {
        for (int i = 0; i < specs.size(); i++) {
            specMap.put(specs.get(i).id, specs.get(i));
        }
    }

    public static ScreenRegistry load(Context main) {
        try {
            specs.clear();
            routes.clear();
            specMap.clear();

            String SpecData = readAsset(main, "screen_registry.json");

            specs.addAll(parseAssetJsonString(SpecData));
            return new ScreenRegistry();
        } catch (IOException | JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    private static String readAsset(Context context, String path) throws IOException {
        InputStream input = context.getAssets().open(path);
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        byte[] buffer = new byte[8192];
        int length;
        while((length = input.read(buffer)) != -1) {
            output.write(buffer, 0, length);
        }
        return output.toString("UTF-8");
    }

    private static List<spec> parseAssetJsonString(String data) throws JSONException {
        List<spec> specList = new ArrayList<>();
        JSONArray InfoArray = new JSONArray(data);
        for(int i = 0; i < InfoArray.length(); i++) {
            JSONObject object = InfoArray.getJSONObject(i);
            String id = object.getString("id");
            String name = object.getString("name");
            int module = object.getInt("module");
            String layout = object.getString("layout");
            String background = object.getString("background");
            String kind = object.getString("kind");
            boolean primary = object.getBoolean("primary");
            int designWidth = object.getInt("designWidth");
            int designHeight = object.getInt("designHeight");

            JSONArray routesArray = object.getJSONArray("routes");
            List<route> routesList = new ArrayList<>();
            for (int j = 0; j < routesArray.length(); j++) {
                JSONObject routeObj = routesArray.getJSONObject(j);
                routesList.add(new route(
                    routeObj.getString("view"),
                    routeObj.optString("target", ""),
                    routeObj.getString("action"),
                    routeObj.getString("label")
                ));
            }

            spec item = new spec(id, name, module, layout, background, kind, routesList, primary, designWidth, designHeight);
            specList.add(item);
        }
        return specList;
    }

    //get a specific screen
    public static spec get(String id){
        return specMap.get(id);
    }
}