package com.smartaudit.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Optional configuration for smart-audit. No property is required for the defaults to work. */
@ConfigurationProperties(prefix = "smart-audit")
public class SmartAuditProperties {

    /** Enable the smart-audit aspect. Default: {@code true}. */
    private boolean enabled = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
