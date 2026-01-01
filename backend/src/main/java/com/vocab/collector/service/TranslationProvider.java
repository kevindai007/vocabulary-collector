package com.vocab.collector.service;

public interface TranslationProvider {
    String translate(String text, String sourceLang, String targetLang);
}
