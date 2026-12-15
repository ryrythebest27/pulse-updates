package ultrafps.pulse.phone.apps;
/** Check nesting before Gson allocates a tree or recursively deserializes an imported save. */
public final class BoundedJson {
    private BoundedJson(){}
    public static String check(String json){
        int depth=0;boolean quoted=false,escape=false;
        for(int i=0;i<json.length();i++){
            char ch=json.charAt(i);
            if(quoted){if(escape)escape=false;else if(ch=='\\')escape=true;else if(ch=='"')quoted=false;}
            else if(ch=='"')quoted=true;
            else if(ch=='{'||ch=='['){if(++depth>64)throw new IllegalArgumentException("Save nesting exceeds its limit");}
            else if(ch=='}'||ch==']'){if(--depth<0)throw new IllegalArgumentException("Invalid save nesting");}
        }
        if(depth!=0||quoted)throw new IllegalArgumentException("Incomplete save data");return json;
    }
}
