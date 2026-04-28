#!/bin/bash

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

base_path="c:\\Users\\Koranteng\\Documents\\Programming\\Spring_Boot\\Certificate-Management-System\\src\\main\\java\\com\\cms"
total_comments=0
files_modified=0

# Function to process each Java file
process_java_file() {
    local file="$1"
    local comments_added=0
    local temp_file="${file}.tmp"
    local in_multiline_comment=0
    local prev_was_comment=0
    
    while IFS= read -r line; do
        # Check if we're in a multiline comment
        if [[ "$line" =~ /\* ]]; then
            in_multiline_comment=1
        fi
        if [[ "$in_multiline_comment" == 1 ]]; then
            echo "$line" >> "$temp_file"
            if [[ "$line" =~ \*/ ]]; then
                in_multiline_comment=0
                prev_was_comment=1
            fi
            continue
        fi
        
        # Check if this line is a comment
        if [[ "$line" =~ ^[[:space:]]*//.* ]]; then
            echo "$line" >> "$temp_file"
            prev_was_comment=1
            continue
        fi
        
        # Check if this line is a method declaration (and not inline)
        if [[ "$line" =~ ^[[:space:]]*(public|private|protected)[[:space:]]+(static[[:space:]]+)?.+\([^)]*\)[[:space:]]*(\{|$) ]]; then
            # Skip getters, setters, main, constructors with no body
            if ! [[ "$line" =~ (get|set)[A-Z] ]] && ! [[ "$line" =~ main\( ]] && ! [[ "$line" =~ \{\s*\} ]]; then
                if [[ $prev_was_comment == 0 ]]; then
                    # Extract method name for comment
                    method_name=$(echo "$line" | grep -oP '(?<= )\w+(?=\()' | tail -1)
                    if [[ ! -z "$method_name" ]]; then
                        # Add a generic comment
                        indent=$(echo "$line" | sed 's/[^ ].*//') 
                        echo "${indent}// Processes $method_name" >> "$temp_file"
                        ((comments_added++))
                    fi
                fi
            fi
        fi
        
        echo "$line" >> "$temp_file"
        prev_was_comment=0
        
    done < "$file"
    
    if [ $comments_added -gt 0 ]; then
        mv "$temp_file" "$file"
        ((files_modified++))
        ((total_comments+=$comments_added))
        echo -e "${GREEN}✓${NC} $(basename $file): $comments_added comments"
    else
        rm -f "$temp_file"
        echo -e "${YELLOW}-${NC} $(basename $file): no changes"
    fi
}

# Find and process all Java files
echo "Processing Java files..."
find "$base_path" -name "*.java" -print0 | while IFS= read -r -d '' file; do
    process_java_file "$file"
done

echo -e "\n${GREEN}Done!${NC}"
