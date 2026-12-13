package com.example.addon.modules;

import dev.myriadclient.testkit.MyriadTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GreeterTest {
	@Test
	void releasesResourcesOnDisable() {
		try (var client = MyriadTest.create()) {
			var greeter = client.register(new Greeter());
			greeter.enable();
			assertTrue(greeter.isEnabled());
			client.tick();
			greeter.disable();
			client.assertReleased(greeter);
		}
	}
}
