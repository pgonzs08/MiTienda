package es.ugr.dss.mitienda.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class SessionManagerTest {

    private SessionManager session;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        session = new SessionManager(context);
        session.clearSession();
    }

    @Test
    public void inicialmente_noHaySesion() {
        assertFalse(session.isLoggedIn());
        assertNull(session.getUsername());
        assertNull(session.getToken());
    }

    @Test
    public void guardarSesion() {
        session.saveSession("admin", "tok");

        assertTrue(session.isLoggedIn());
        assertEquals("admin", session.getUsername());
        assertEquals("tok", session.getToken());
    }

    @Test
    public void laSesionPersisteEntreInstancias() {
        session.saveSession("ana", null);

        SessionManager other = new SessionManager(ApplicationProvider.getApplicationContext());
        assertTrue(other.isLoggedIn());
        assertEquals("ana", other.getUsername());
    }

    @Test
    public void cerrarSesion_borraTodo() {
        session.saveSession("admin", "tok");

        session.clearSession();

        assertFalse(session.isLoggedIn());
        assertNull(session.getUsername());
        assertNull(session.getToken());
    }
}
