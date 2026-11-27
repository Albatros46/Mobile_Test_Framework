package com.servet.mobile.app.mydemo;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;

import com.servet.mobile.app.mydemo.pages.CartPage;
import com.servet.mobile.app.mydemo.pages.CatalogPage;
import com.servet.mobile.app.mydemo.pages.LoginPage;
import com.servet.mobile.app.mydemo.pages.ProductPage;
import com.servet.mobile.app.mydemo.pages.WebAddressPage;
import com.servet.mobile.app.mydemo.pages.WebViewPage;
import com.servet.mobile.core.config.Platform;
import com.servet.mobile.core.pages.OnlyOn;

import io.appium.java_client.pagefactory.AndroidFindAll;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.AndroidFindBys;
import io.appium.java_client.pagefactory.iOSXCUITFindAll;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBys;

/**
 * Cihaz gerektirmeden: her WebElement / List&lt;WebElement&gt; alanının iki platform locator'ı vardır,
 * yalnızca @OnlyOn ile işaretli alan tek platformda kalabilir ve karşı platform locator'ı taşımaz.
 */
@Tag("unit")
class PageLocatorCoverageTest {

    private static final List<Class<?>> PAGES = List.of(CatalogPage.class, ProductPage.class, CartPage.class,
            LoginPage.class, WebAddressPage.class, WebViewPage.class);

    @Test
    void everyElementFieldHasBothLocatorsUnlessOnlyOn() {
        List<String> violations = new ArrayList<>();
        for (Class<?> page : PAGES) {
            for (Field field : page.getDeclaredFields()) {
                if (isElementField(field)) {
                    check(page, field, violations);
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    @Test
    void everyPageDeclaresElementFields() {
        for (Class<?> page : PAGES) {
            assertThat(List.of(page.getDeclaredFields())).as(page.getSimpleName())
                    .anyMatch(PageLocatorCoverageTest::isElementField);
        }
    }

    @Test
    void onlyOnFieldsStateAReason() {
        for (Class<?> page : PAGES) {
            for (Field field : page.getDeclaredFields()) {
                OnlyOn onlyOn = field.getAnnotation(OnlyOn.class);
                if (onlyOn != null) {
                    assertThat(onlyOn.reason()).as(page.getSimpleName() + "." + field.getName()).isNotBlank();
                }
            }
        }
    }

    private static void check(Class<?> page, Field field, List<String> violations) {
        String name = page.getSimpleName() + "." + field.getName();
        boolean android = field.isAnnotationPresent(AndroidFindBy.class)
                || field.isAnnotationPresent(AndroidFindBys.class) || field.isAnnotationPresent(AndroidFindAll.class);
        boolean ios = field.isAnnotationPresent(iOSXCUITFindBy.class)
                || field.isAnnotationPresent(iOSXCUITFindBys.class) || field.isAnnotationPresent(iOSXCUITFindAll.class);
        OnlyOn onlyOn = field.getAnnotation(OnlyOn.class);
        if (onlyOn == null) {
            if (!android) {
                violations.add(name + ": missing Android locator");
            }
            if (!ios) {
                violations.add(name + ": missing iOS locator");
            }
        } else if (onlyOn.value() == Platform.ANDROID) {
            if (!android) {
                violations.add(name + ": missing Android locator");
            }
            if (ios) {
                violations.add(name + ": has an iOS locator but is Android only");
            }
        } else {
            if (!ios) {
                violations.add(name + ": missing iOS locator");
            }
            if (android) {
                violations.add(name + ": has an Android locator but is iOS only");
            }
        }
    }

    private static boolean isElementField(Field field) {
        if (WebElement.class.isAssignableFrom(field.getType())) {
            return true;
        }
        if (field.getType() == List.class && field.getGenericType() instanceof ParameterizedType generic) {
            Type argument = generic.getActualTypeArguments()[0];
            return argument == WebElement.class;
        }
        return false;
    }
}
