package com.braintribe.gm.security.test.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;

import org.junit.Test;

import com.braintribe.model.processing.securityservice.impl.Roles;
import com.braintribe.model.securityservice.AuthenticatedUserSession;
import com.braintribe.model.usersession.UserSession;

public class RolesTest {

	@Test
	public void externalSessionReceivesImplicitAllRoleWithoutLosingItsRoles() {
		UserSession session = UserSession.T.create();
		session.setEffectiveRoles(Collections.singleton("clerk"));
		AuthenticatedUserSession authentication = AuthenticatedUserSession.T.create();
		authentication.setUserSession(session);

		assertThat(Roles.authenticatedCredentialsEffectiveRoles(authentication)).containsExactlyInAnyOrder("clerk", "$all");
		assertThat(session.getEffectiveRoles()).containsExactly("clerk");
	}
}
