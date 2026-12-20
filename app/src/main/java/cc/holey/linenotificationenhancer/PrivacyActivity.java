package cc.holey.linenotificationenhancer;

import android.widget.LinearLayout;

public final class PrivacyActivity extends InformationActivity {
    @Override protected int titleResource() { return R.string.privacy; }
    @Override protected int introductionResource() { return R.string.privacy_intro; }
    @Override protected void addSections(LinearLayout parent) {
        bulletSection(parent, R.string.privacy_access_title, R.string.privacy_access_body);
        bulletSection(parent, R.string.privacy_memory_title, R.string.privacy_memory_body);
        bulletSection(parent, R.string.privacy_system_title, R.string.privacy_system_body);
        bulletSection(parent, R.string.privacy_settings_title, R.string.privacy_settings_body);
        bulletSection(parent, R.string.privacy_lock_title, R.string.privacy_lock_body);
        bulletSection(parent, R.string.privacy_network_title, R.string.privacy_network_body);
        bulletSection(parent, R.string.privacy_contribution_title, R.string.privacy_contribution_body);
        bulletSection(parent, R.string.privacy_control_title, R.string.privacy_control_body);
        linkSection(parent, R.string.official_privacy_policy, R.string.view_official_privacy_policy, getString(R.string.official_privacy_url));
    }
}
