package com.simats.scvbt.utils;
import android.util.Patterns;
public final class ValidationUtils { public static boolean email(String s){return s!=null&&Patterns.EMAIL_ADDRESS.matcher(s.trim()).matches();} public static boolean password(String s){return s!=null&&s.length()>=8;} private ValidationUtils(){} }
