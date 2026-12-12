package xyz.ximanta.xppstore;
import org.junit.Test;
import static org.junit.Assert.*;
public class VersionTest {
 @Test public void numericOrder(){assertEquals(Integer.valueOf(1),Version.compare("v1.10.0","1.9.9"));assertEquals(Integer.valueOf(0),Version.compare("v1.2","1.2.0"));assertEquals(Integer.valueOf(-1),Version.compare("1.0.0","v2.0"));}
 @Test public void ambiguousVersions(){assertNull(Version.compare("v1.4.x0-ultimate","1.3"));assertNull(Version.compare("1.0-beta","1.0"));}
 @Test public void assetRules(){assertTrue(Version.allowedAsset("App-v1.apk",""));assertFalse(Version.allowedAsset("app-unsigned.apk",""));assertFalse(Version.allowedAsset("wirelink-admin.apk","keeper"));assertTrue(Version.allowedAsset("wirelink-keeper.apk","keeper"));assertFalse(Version.allowedAsset("app.aab",""));}
}
