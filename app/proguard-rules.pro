# Keep serialized enum names intact for JSON storage and NFC brand/category mapping
-keepclassmembers enum com.iccardwallet.app.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

-keep enum com.iccardwallet.app.model.IcCardBrand
-keep enum com.iccardwallet.app.model.TransactionCategory

# Preserve line numbers and source file names for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
