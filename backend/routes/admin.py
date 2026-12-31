from functools import wraps
from flask import Blueprint, request, jsonify
from flask_login import login_required, current_user
from ..extensions import db
from ..models import CatalogItem

admin = Blueprint("admin", __name__, url_prefix="/api/admin")

def admin_only(fn):
    @wraps(fn)
    @login_required
    def wrapper(*args, **kwargs):
        if current_user.role != "admin":
            return jsonify({"error": "Admin access required"}), 403
        return fn(*args, **kwargs)
    return wrapper

@admin.get("/catalog")
@admin_only
def list_catalog():
    items = CatalogItem.query.order_by(CatalogItem.created_at.desc()).all()
    return jsonify({"items": [x.to_dict() for x in items]})

@admin.post("/catalog")
@admin_only
def add_content():
    data = request.get_json(silent=True) or {}
    title = str(data.get("title", "")).strip()
    media_type = data.get("media_type")

    if not title or len(title) > 250:
        return jsonify({"error": "Invalid title"}), 400
    if media_type not in ("movie", "tv"):
        return jsonify({"error": "Invalid media_type"}), 400

    tmdb_id = data.get("tmdb_id")
    if tmdb_id is not None:
        try:
            tmdb_id = int(tmdb_id)
            if tmdb_id <= 0:
                raise ValueError()
        except (ValueError, TypeError):
            return jsonify({"error": "Invalid TMDB ID"}), 400
        if CatalogItem.query.filter_by(tmdb_id=tmdb_id).first():
            return jsonify({"error": "Already exists"}), 409

    try:
        rating = float(data.get("rating", 0))
        if not 0 <= rating <= 10:
            raise ValueError()
    except (ValueError, TypeError):
        return jsonify({"error": "Invalid rating"}), 400

    base = "-".join(title.lower().split())[:250]
    slug = base
    counter = 2
    while CatalogItem.query.filter_by(slug=slug).first():
        slug = f"{base}-{counter}"
        counter += 1

    item = CatalogItem(
        tmdb_id=tmdb_id,
        title=title,
        slug=slug,
        media_type=media_type,
        overview=str(data.get("overview", ""))[:10000],
        poster_path=data.get("poster_path"),
        backdrop_path=data.get("backdrop_path"),
        release_date=data.get("release_date"),
        rating=rating,
        featured=data.get("featured", False) is True
    )
    db.session.add(item)
    db.session.commit()
    return jsonify({"message": "Content added", "item": item.to_dict()}), 201

@admin.patch("/catalog/<int:item_id>")
@admin_only
def update_content(item_id):
    item = db.session.get(CatalogItem, item_id)
    if not item:
        return jsonify({"error": "Content not found"}), 404

    data = request.get_json(silent=True) or {}
    for field in ("title", "overview", "poster_path", "backdrop_path", "release_date"):
        if field in data:
            setattr(item, field, data[field])

    if "media_type" in data:
        if data["media_type"] not in ("movie", "tv"):
            return jsonify({"error": "Invalid media_type"}), 400
        item.media_type = data["media_type"]

    if "rating" in data:
        try:
            rating = float(data["rating"])
            if not 0 <= rating <= 10:
                raise ValueError()
            item.rating = rating
        except (ValueError, TypeError):
            return jsonify({"error": "Invalid rating"}), 400

    if "featured" in data:
        if not isinstance(data["featured"], bool):
            return jsonify({"error": "featured must be boolean"}), 400
        item.featured = data["featured"]

    db.session.commit()
    return jsonify({"message": "Updated", "item": item.to_dict()})

@admin.delete("/catalog/<int:item_id>")
@admin_only
def delete_content(item_id):
    item = db.session.get(CatalogItem, item_id)
    if not item:
        return jsonify({"error": "Content not found"}), 404
    db.session.delete(item)
    db.session.commit()
    return jsonify({"message": "Deleted"})
