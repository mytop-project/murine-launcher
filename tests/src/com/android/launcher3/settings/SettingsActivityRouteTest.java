package com.android.launcher3.settings;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.os.Bundle;
import androidx.test.filters.SmallTest;
import com.android.launcher3.util.LauncherMultivalentJUnit;
import org.junit.Test;
import org.junit.runner.RunWith;

@SmallTest
@RunWith(LauncherMultivalentJUnit.class)
public class SettingsActivityRouteTest {
    private static final String ROOT = "app.murinelauncher.settings.SettingsRootFragment";
    private static final String LEAF = "app.murinelauncher.settings.SettingsHomeFragment";

    @Test public void defaultRootDelegatesButExplicitNativeLeavesDoNot() {
        assertTrue(SettingsActivity.shouldDelegateRoot(new Intent(), null, ROOT));
        assertTrue(SettingsActivity.shouldDelegateRoot(new Intent().putExtra(SettingsActivity.EXTRA_FRAGMENT, ROOT), null, ROOT));
        assertFalse(SettingsActivity.shouldDelegateRoot(new Intent().putExtra(SettingsActivity.EXTRA_FRAGMENT, LEAF), null, ROOT));
    }

    @Test public void recreationAndNativeRootKeyArgumentsStayNative() {
        assertFalse(SettingsActivity.shouldDelegateRoot(new Intent(), new Bundle(), ROOT));
        assertFalse(SettingsActivity.shouldDelegateRoot(new Intent().putExtra(SettingsActivity.EXTRA_FRAGMENT_ARGS, new Bundle()), null, ROOT));
        assertFalse(SettingsActivity.shouldDelegateRoot(new Intent().putExtra(SettingsActivity.EXTRA_FRAGMENT_ROOT_KEY, "nested"), null, ROOT));
        assertFalse(SettingsActivity.shouldDelegateRoot(new Intent().putExtra(SettingsActivity.EXTRA_FRAGMENT_HIGHLIGHT_KEY, "setting"), null, ROOT));
    }
}
