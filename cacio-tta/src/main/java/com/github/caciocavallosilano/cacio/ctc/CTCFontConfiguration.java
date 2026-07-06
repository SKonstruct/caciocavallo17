package com.github.caciocavallosilano.cacio.ctc;

import sun.awt.FontConfiguration;
import sun.font.SunFontManager;
import java.nio.charset.Charset;

public class CTCFontConfiguration extends FontConfiguration {
    private java.util.HashMap<String, String> filenameMappings = new java.util.HashMap<>();

    public CTCFontConfiguration(SunFontManager fm) {
        super(fm);
        System.err.println("[CTCFontConfig] constructor: super(fm) complete");
        boolean initResult = init();
        System.err.println("[CTCFontConfig] init() returned: " + initResult);
        loadFilenameMappings();
        System.err.println("[CTCFontConfig] constructor complete, mappings=" + filenameMappings.size());
    }

    private void loadFilenameMappings() {
        String javaHome = System.getProperty("java.home");
        System.err.println("[CTCFontConfig] loadFilenameMappings: java.home=" + javaHome);
        if (javaHome == null) {
            return;
        }
        java.io.File propFile = new java.io.File(javaHome + java.io.File.separator + "lib" + java.io.File.separator + "fontconfig.properties");
        System.err.println("[CTCFontConfig] Looking for fontconfig.properties at: " + propFile.getAbsolutePath());
        if (!propFile.exists()) {
            System.err.println("[CTCFontConfig] File does not exist!");
            return;
        }
        try (java.io.FileInputStream fis = new java.io.FileInputStream(propFile)) {
            java.util.Properties props = new java.util.Properties();
            props.load(fis);
            System.err.println("[CTCFontConfig] Loaded properties count: " + props.size());
            for (String key : props.stringPropertyNames()) {
                if (key.startsWith("filename.")) {
                    String xlfd = key.substring("filename.".length());
                    String filename = props.getProperty(key);
                    filenameMappings.put(xlfd.toLowerCase(), filename);
                }
            }
            System.err.println("[CTCFontConfig] filenameMappings count: " + filenameMappings.size());
        } catch (java.io.IOException e) {
            System.err.println("[CTCFontConfig] Exception while reading properties: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public String getFallbackFamilyName(String fontName, String defaultFallback) {
        return defaultFallback;
    }

    @Override
    protected void initReorderMap() {
    }

    @Override
    protected String getEncoding(String awtFontName, String characterSubsetName) {
        int beginIndex = awtFontName.indexOf("-", 1);
        for (int i = 0; i < 12 && beginIndex != -1; i++) {
            beginIndex = awtFontName.indexOf("-", beginIndex + 1);
        }
        int endIndex = awtFontName.indexOf("-", beginIndex + 1);

        String encoding = "default";
        if (beginIndex >= 0 && endIndex >= 0) {
            encoding = awtFontName.substring(beginIndex + 1, endIndex);
        }
        return encoding;
    }

    @Override
    protected String getFaceNameFromComponentFontName(String componentFontName) {
        return null;
    }

    @Override
    protected String getFileNameFromComponentFontName(String componentFontName) {
        System.err.println("[CTCFontConfig] getFileNameFromComponentFontName: '" + componentFontName + "'");
        
        // 1. Try local filenameMappings first
        String filename = filenameMappings.get(componentFontName.toLowerCase());
        if (filename != null) {
            String resolved = mapFileName(filename);
            System.err.println("[CTCFontConfig] Resolved via filenameMappings: " + resolved);
            return resolved;
        }
        
        // 2. Direct pattern matching fallback for DejaVu fonts to guarantee resolution on iOS
        String patternResolved = resolveDejaVuFont(componentFontName);
        if (patternResolved != null) {
            String resolved = mapFileName(patternResolved);
            System.err.println("[CTCFontConfig] Resolved via DejaVu pattern fallback: " + resolved);
            return resolved;
        }
        
        // 3. Fallback to CTCFontManager
        String fallback = CTCFontManager.getInstance().getFileNameFromXLFD(componentFontName);
        System.err.println("[CTCFontConfig] Fallback to CTCFontManager: " + fallback);
        return fallback;
    }

    private String resolveDejaVuFont(String componentFontName) {
        if (componentFontName == null) {
            return null;
        }
        String lower = componentFontName.toLowerCase();
        
        boolean isMono = lower.contains("mono");
        boolean isSerif = lower.contains("serif");
        
        boolean isBold = lower.contains("bold") || lower.contains("-bold-") || lower.contains("-b-");
        boolean isItalic = lower.contains("italic") || lower.contains("oblique") || lower.contains("-i-") || lower.contains("-o-");
        
        if (isMono) {
            if (isBold && isItalic) return "DejaVuSansMono-BoldOblique.ttf";
            if (isBold) return "DejaVuSansMono-Bold.ttf";
            if (isItalic) return "DejaVuSansMono-Oblique.ttf";
            return "DejaVuSansMono.ttf";
        } else if (isSerif) {
            if (isBold && isItalic) return "DejaVuSerif-BoldItalic.ttf";
            if (isBold) return "DejaVuSerif-Bold.ttf";
            if (isItalic) return "DejaVuSerif-Italic.ttf";
            return "DejaVuSerif.ttf";
        } else {
            if (isBold && isItalic) return "DejaVuSans-BoldOblique.ttf";
            if (isBold) return "DejaVuSans-Bold.ttf";
            if (isItalic) return "DejaVuSans-Oblique.ttf";
            return "DejaVuSans.ttf";
        }
    }

    @Override
    public sun.awt.FontDescriptor[] getFontDescriptors(String fontName, int style) {
        return new sun.awt.FontDescriptor[0];
    }

    @Override
    protected Charset getDefaultFontCharset(String fontName) {
        return Charset.forName("UTF-8");
    }

    @Override
    public String getExtraFontPath() {
        return null;
    }

    @Override
    public String getVersion() {
        System.err.println("[CTCFontConfig] getVersion() called — tables loaded");
        return "1";
    }

    @Override
    protected String mapFileName(String fileName) {
        if (fileName != null && !fileName.startsWith("/")) {
            String result = SunFontManager.jreFontDirName + java.io.File.separator + fileName;
            System.err.println("[CTCFontConfig] mapFileName: " + fileName + " → " + result);
            return result;
        }
        System.err.println("[CTCFontConfig] mapFileName: " + fileName + " (passthrough)");
        return fileName;
    }
}
