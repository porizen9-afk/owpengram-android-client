package org.telegram.ui;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.owpengram.OwpengramServers;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

final class RuiGramAbout {
    private RuiGramAbout() {}

    static void show(BaseFragment parent) {
        if (parent.getParentActivity() == null) return;
        boolean ru = "ru".equals(LocaleController.getInstance().getCurrentLocale().getLanguage());
        parent.showDialog(new AlertDialog.Builder(parent.getParentActivity(), parent.getResourceProvider())
            .setTitle(LocaleController.getString(R.string.AppName))
            .setMessage(ru
                ? "Клиент на основе Telegram для Android и OwpenGram.\n\nДанные коллекций от @GiftChanges."
                : "Based on Telegram for Android and OwpenGram.\n\nCollection data by @GiftChanges.")
            .setPositiveButton(LocaleController.getString(R.string.OK), null)
            .setNeutralButton("GitHub", (dialog, which) -> Browser.openUrl(parent.getParentActivity(), OwpengramServers.SERVER_REPO_URL))
            .create());
    }
}
