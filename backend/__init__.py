from dotenv import load_dotenv
load_dotenv()

from flask import Flask, jsonify, render_template
from .config import Config
from .extensions import db, cors, login_manager

def create_app():
    app = Flask(__name__, template_folder="../frontend/templates", static_folder="../frontend/static", static_url_path="/static")
    app.config.from_object(Config)
    if not app.config.get("SECRET_KEY") or app.config["SECRET_KEY"] == "change-this-secret-before-deployment":
        raise RuntimeError("Set a secure SECRET_KEY in the environment before starting the app.")

    db.init_app(app)
    login_manager.init_app(app)
    login_manager.login_view = None

    from .models import User
    @login_manager.user_loader
    def load_user(user_id):
        return db.session.get(User, int(user_id))

    from .routes.api import api
    from .routes.auth import auth
    from .routes.discover import discover
    from .routes.details import details
    from .routes.admin import admin
    from .routes.user import user
    app.register_blueprint(api)
    app.register_blueprint(auth)
    app.register_blueprint(discover)
    app.register_blueprint(details)
    app.register_blueprint(admin)
    app.register_blueprint(user)

    @app.after_request
    def security_headers(response):
        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["X-Frame-Options"] = "SAMEORIGIN"
        response.headers["Referrer-Policy"] = "strict-origin-when-cross-origin"
        response.headers["Permissions-Policy"] = "camera=(), microphone=(), geolocation=()"
        return response

    @app.get("/")
    def home():
        return render_template("index.html")

    @app.errorhandler(404)
    def not_found(error):
        return jsonify({"error": "Route not found"}), 404

    @app.errorhandler(401)
    def unauthorized(error):
        return jsonify({"error": "Authentication required"}), 401

    with app.app_context():
        db.create_all()

    return app
