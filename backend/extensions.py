from flask_sqlalchemy import SQLAlchemy
from flask_cors import CORS

db = SQLAlchemy()
cors = CORS()

from flask_login import LoginManager

login_manager = LoginManager()
