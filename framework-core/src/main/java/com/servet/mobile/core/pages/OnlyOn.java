package com.servet.mobile.core.pages;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.servet.mobile.core.config.Platform;

/** Yalnızca tek platformda locator'ı olan sayfa alanını işaretler; neden açıklanır. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface OnlyOn {

    Platform value();

    String reason();
}
