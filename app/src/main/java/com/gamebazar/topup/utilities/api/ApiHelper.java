package com.gamebazar.topup.utilities.api;


import com.gamebazar.topup.helper.security.Security;

public class ApiHelper {
    static {
        System.loadLibrary("native-lib");
    }

    public static native String GETBASEURL();
    public static native String GETIMAGEURL();

    public static final String KEY_BASE_URL = Security.decryptData(GETBASEURL());
    public static final String KEY_IMAGE_URL = Security.decryptData(GETIMAGEURL());
    public static final String KEY_PRODUCT = KEY_BASE_URL + "products";
    public static final String KEY_BANNER = KEY_BASE_URL + "slider-image";
    public static final String KEY_PRODUCT_INFO = KEY_BASE_URL + "product";
    public static final String KEY_ADD_ORDER = KEY_BASE_URL + "add-order";
    public static final String KEY_GET_ORDER = KEY_BASE_URL + "my-orders";
    public static final String KEY_GET_PAYMENT = KEY_BASE_URL + "payment-method";
    // v2 screens (app 1.1+); the endpoints above stay for app 1.0.
    public static final String KEY_APP_HOME = KEY_BASE_URL + "app-home";
    public static final String KEY_APP_PRODUCT = KEY_BASE_URL + "app-product";
    public static final String KEY_APP_NAME_CHECK = KEY_BASE_URL + "app-name-check";




}
