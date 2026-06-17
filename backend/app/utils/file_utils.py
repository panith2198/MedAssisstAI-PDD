import os
import re

def clean_source_path(title_or_path: str) -> str:
    """
    Cleans up a raw file path, title, or chunk ID containing directories/extensions/hashes
    to return a clean, user-friendly title.
    """
    if not title_or_path:
        return "Medical Reference"
    
    # 1. Truncate any 64-character hex hash (like SHA-256 checksums)
    hex_pattern = r"(?<![a-fA-F0-9])([a-fA-F0-9]{64})(?![a-fA-F0-9])"
    match = re.search(hex_pattern, title_or_path)
    if match:
        full_hash = match.group(1)
        truncated = f"{full_hash[:8]}...{full_hash[-4:]}"
        title_or_path = title_or_path.replace(full_hash, truncated)
        
    # Replace backslashes with forward slashes for cross-platform processing
    cleaned = title_or_path.replace("\\", "/")
    
    # 2. Check if it looks like a filepath
    if "/" in cleaned or cleaned.lower().endswith((".txt", ".md", ".pdf", ".json", ".csv")):
        base = cleaned.split("/")[-1]
        name, _ = os.path.splitext(base)
        name = re.sub(r'[_-]', ' ', name)
        return name.title().strip()
        
    # 3. Otherwise, clean underscores/dashes and title-case
    result = re.sub(r'[_-]', ' ', title_or_path)
    return result.title().strip()
