package io.github.uriakleahcim.nextcloud.tool.runtime;

import io.github.uriakleahcim.nextcloud.security.PrincipalContext;
import io.github.uriakleahcim.nextcloud.tool.api.ToolDescriptor;

public interface ToolPolicyInterceptor {
    ToolPolicyDecision evaluate(ToolDescriptor descriptor, PrincipalContext principalContext);
}
