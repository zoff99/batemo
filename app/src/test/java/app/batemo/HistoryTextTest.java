package app.batemo;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HistoryTextTest
{
    @Test
    public void writtenHistoryCanBeReadAgain()
    {
        String text = "1000,57,0;2000,56,0;3000,56,1;";
        BatteryHistory history = HistoryText.read(text);
        assertEquals(3, history.size());
        assertEquals(text, HistoryText.write(history));
    }

    @Test
    public void emptyTextGivesEmptyHistory()
    {
        assertEquals(0, HistoryText.read("").size());
        assertEquals("", HistoryText.write(new BatteryHistory()));
    }

    @Test
    public void damagedSamplesAreSkipped()
    {
        String text = "1000,57,0;hello;;,,;x,y,z;99999999999999999999,1,0;2000,56,0";
        assertEquals("1000,57,0;2000,56,0;", HistoryText.write(HistoryText.read(text)));
    }
}
