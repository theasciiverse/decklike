module decklike {
    requires java.desktop;
    requires com.googlecode.lanterna;
    requires org.apache.logging.log4j.core;
    requires it.unimi.dsi.fastutil;
    requires org.checkerframework.checker.qual;
    requires com.google.gson;
    requires ini4j;
    requires org.apache.logging.log4j;
    requires org.apache.commons.rng.simple;
    requires org.apache.commons.rng.core;
    requires org.apache.commons.rng.api;
    requires jdk.unsupported;

    opens decklike to com.google.gson;
    opens decklike.world to com.google.gson;
    opens decklike.entity to com.google.gson;

    exports decklike;
    exports decklike.option;
    exports decklike.assets;
    exports decklike.render.screen;
    exports decklike.world;
    exports decklike.entity;

    opens decklike.assets to com.google.gson;
    exports decklike.data;
    opens decklike.data to com.google.gson;
}