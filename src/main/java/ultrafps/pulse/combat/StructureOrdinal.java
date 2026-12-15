package ultrafps.pulse.combat;

import java.util.Locale;

public record StructureOrdinal(String name,int rank) {
    public static StructureOrdinal parse(String value){
        String text=value.toLowerCase(Locale.ROOT);
        int end=text.length(),start=end;
        while(start>0&&text.charAt(start-1)>='0'&&text.charAt(start-1)<='9')start--;
        if(start==end)return new StructureOrdinal(text,1);
        try{
            int rank=Integer.parseInt(text.substring(start));
            if(start==0||rank<1||rank>1000)throw new NumberFormatException();
            return new StructureOrdinal(text.substring(0,start),rank);
        }catch(NumberFormatException e){throw new IllegalArgumentException("Use a structure name followed by a number from 1 to 1000, like village2 or mansion3.");}
    }
    public static String label(int rank){
        int last=rank%100;
        String suffix=last>=11&&last<=13?"th":switch(rank%10){case 1->"st";case 2->"nd";case 3->"rd";default->"th";};
        return rank+suffix;
    }
}
