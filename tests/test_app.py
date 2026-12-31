import unittest
from app import app
from backend.extensions import db

class SecretCinemaTests(unittest.TestCase):
    def setUp(self):
        app.config["TESTING"] = True
        self.client = app.test_client()

    def test_home_page(self):
        response = self.client.get("/")
        self.assertEqual(response.status_code, 200)

    def test_css_file(self):
        self.assertEqual(
            self.client.get("/static/css/style.css").status_code, 200
        )

    def test_js_file(self):
        self.assertEqual(
            self.client.get("/static/js/app.js").status_code, 200
        )

    def test_database(self):
        with app.app_context():
            result = db.session.execute(db.text("SELECT 1")).scalar()
            self.assertEqual(result, 1)

    def test_watchlist_requires_login(self):
        self.assertEqual(
            self.client.get("/api/user/watchlist").status_code, 401
        )

    def test_history_requires_login(self):
        self.assertEqual(
            self.client.get("/api/user/history").status_code, 401
        )

    def test_admin_requires_login(self):
        self.assertEqual(
            self.client.get("/api/admin/catalog").status_code, 401
        )

    def test_security_headers(self):
        response = self.client.get("/")
        self.assertEqual(
            response.headers.get("X-Content-Type-Options"), "nosniff"
        )
        self.assertEqual(
            response.headers.get("X-Frame-Options"), "SAMEORIGIN"
        )

if __name__ == "__main__":
    unittest.main(verbosity=2)
