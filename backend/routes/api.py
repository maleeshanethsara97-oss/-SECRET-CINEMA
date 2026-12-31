from flask import Blueprint, jsonify, request
from ..models import CatalogItem

api = Blueprint("api", __name__, url_prefix="/api")

@api.get("/health")
def health():
    return jsonify({
        "status": "online",
        "app": "SECRET CINEMA",
        "backend": "ready"
    })

@api.get("/catalog")
def catalog():
    query = CatalogItem.query

    media_type = request.args.get("type")
    if media_type in ("movie", "tv"):
        query = query.filter_by(media_type=media_type)

    if request.args.get("featured") == "true":
        query = query.filter_by(featured=True)

    page = max(request.args.get("page", 1, type=int), 1)
    per_page = min(max(request.args.get("limit", 20, type=int), 1), 50)
    pagination = query.order_by(CatalogItem.created_at.desc()).paginate(
        page=page, per_page=per_page, error_out=False
    )

    return jsonify({
        "items": [item.to_dict() for item in pagination.items],
        "page": page,
        "pages": pagination.pages,
        "total": pagination.total
    })

@api.get("/catalog/<slug>")
def catalog_detail(slug):
    item = CatalogItem.query.filter_by(slug=slug).first()
    if not item:
        return jsonify({"error": "Content not found"}), 404
    return jsonify(item.to_dict())
