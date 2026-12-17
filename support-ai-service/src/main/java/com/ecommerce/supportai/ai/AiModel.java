package com.ecommerce.supportai.ai;

/** The few things the AI features need from an LLM. Keeps Spring AI out of the business logic (and out of tests). */
public interface AiModel {

    /** Free-text answer. */
    String text(String system, String user);

    /** Answer parsed into a Java record/bean. */
    <T> T structured(String system, String user, Class<T> type);

    /** Same, but the model also looks at an image. */
    <T> T structuredFromImage(String system, String user, byte[] image, String mimeType, Class<T> type);
}
