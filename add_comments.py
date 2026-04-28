import os
import re

def analyze_and_comment_java_files(base_path):
    """Add comments to all Java methods without them"""
    
    java_files = []
    for root, dirs, files in os.walk(base_path):
        # Skip target directory
        if 'target' in root:
            continue
        for file in files:
            if file.endswith('.java'):
                java_files.append(os.path.join(root, file))
    
    summary = {}
    
    for java_file in sorted(java_files):
        comments_added = process_file(java_file)
        if comments_added > 0:
            file_rel = os.path.relpath(java_file, base_path)
            summary[file_rel] = comments_added
            print(f"✓ {file_rel}: {comments_added} comments added")
        elif comments_added == 0:
            file_rel = os.path.relpath(java_file, base_path)
            print(f"- {file_rel}: no changes needed")
    
    return summary

def process_file(file_path):
    """Process a single Java file and add comments"""
    with open(file_path, 'r', encoding='utf-8') as f:
        lines = f.readlines()
    
    new_lines = []
    comments_added = 0
    i = 0
    
    while i < len(lines):
        line = lines[i]
        new_lines.append(line)
        
        # Check if this line is a method declaration
        if is_method_line(line) and not should_skip_method(line):
            # Check if previous non-empty line is a comment
            if not has_comment_before(new_lines):
                # Generate appropriate comment
                comment = generate_comment(line)
                if comment:
                    # Insert comment before the method
                    new_lines.insert(-1, comment + '\n')
                    comments_added += 1
        
        i += 1
    
    if comments_added > 0:
        with open(file_path, 'w', encoding='utf-8') as f:
            f.writelines(new_lines)
    
    return comments_added

def is_method_line(line):
    """Check if a line contains a method declaration"""
    stripped = line.strip()
    # Pattern for method declarations
    pattern = r'(public|private|protected)\s+(\w+|\<.*\>)\s+\w+\s*\('
    return bool(re.match(pattern, stripped)) and '{' not in stripped

def should_skip_method(line):
    """Skip trivial getters/setters, main methods, etc."""
    stripped = line.strip().lower()
    if 'main(' in stripped:
        return True
    if re.match(r'public\s+\w+\s+get\w+\s*\(', stripped):
        return True
    if re.match(r'public\s+void\s+set\w+\s*\(', stripped):
        return True
    if '@override' in lines_before or '@test' in lines_before:
        return True
    return False

def has_comment_before(lines):
    """Check if there's a comment before the current line"""
    if not lines:
        return False
    # Look at previous non-empty lines
    for i in range(len(lines) - 2, -1, -1):
        prev_line = lines[i].strip()
        if not prev_line:
            continue
        if prev_line.startswith('//'):
            return True
        if prev_line.startswith('/*') or prev_line.startswith('*'):
            return True
        if prev_line.endswith('*/'):
            return True
        # If we hit another annotation or something else, no comment
        break
    return False

def generate_comment(method_line):
    """Generate an appropriate comment for a method"""
    # Extract method signature
    match = re.search(r'(\w+)\s+(\w+)\s*\(([^)]*)\)', method_line)
    if not match:
        return None
    
    return_type, method_name, params = match.groups()
    
    # Skip getters/setters
    if method_name.startswith('get') and not params:
        return None
    if method_name.startswith('set') and params:
        return None
    if method_name.startswith('is') and not params:
        return None
    
    # Generate description based on method name
    comment = generate_description(method_name, return_type, params)
    return f"    // {comment}"

def generate_description(method_name, return_type, params):
    """Generate a description based on method name and signature"""
    # Convert camelCase to description
    parts = re.findall('[A-Z]?[a-z]+|[A-Z]+(?=[A-Z]|$)|[0-9]+', method_name)
    action_map = {
        'add': 'Adds',
        'create': 'Creates',
        'save': 'Saves',
        'delete': 'Deletes',
        'remove': 'Removes',
        'update': 'Updates',
        'get': 'Retrieves',
        'find': 'Finds',
        'check': 'Checks',
        'is': 'Checks if',
        'verify': 'Verifies',
        'exists': 'Checks if',
        'fetch': 'Fetches',
        'load': 'Loads',
        'import': 'Imports',
        'export': 'Exports',
        'generate': 'Generates',
        'list': 'Retrieves list of',
        'all': 'Retrieves all',
        'count': 'Returns count of',
        'total': 'Returns total count of',
    }
    
    first_word = parts[0].lower() if parts else 'process'
    action = action_map.get(first_word, first_word.capitalize() + 's')
    
    remaining = ' '.join(p.lower() if i > 0 else p for i, p in enumerate(parts[1:]))
    
    if 'void' in return_type:
        return f"{action} {remaining}"
    else:
        return f"{action} {remaining} and returns {return_type.lower()}"

# Run the script
base_path = r"c:\Users\Koranteng\Documents\Programming\Spring_Boot\Certificate-Management-System\src\main\java"
summary = analyze_and_comment_java_files(base_path)

print(f"\n{len(summary)} files modified with {sum(summary.values())} total comments added")
