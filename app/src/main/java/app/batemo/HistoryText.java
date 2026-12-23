package app.batemo;

/**
 * Converts the battery history to text and back, so it can be stored.
 *
 * Each sample is written as "time,level,charging" and ends with a ";".
 * Example: "1700000000000,57,0;1700000900000,56,0;"
 */
final class HistoryText
{
    private static final String SAMPLE_END = ";";
    private static final String VALUE_END = ",";

    private HistoryText()
    {
        // Only static methods, so no object is needed.
    }

    static String write(BatteryHistory history)
    {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < history.size(); i++)
        {
            BatterySample sample = history.get(i);
            text.append(sample.timeMillis);
            text.append(VALUE_END);
            text.append(sample.level);
            text.append(VALUE_END);
            text.append(sample.charging ? 1 : 0);
            text.append(SAMPLE_END);
        }
        return text.toString();
    }

    /** Reads the text. Damaged samples are skipped. */
    static BatteryHistory read(String text)
    {
        BatteryHistory history = new BatteryHistory();
        for (String sampleText : text.split(SAMPLE_END))
        {
            BatterySample sample = readSample(sampleText);
            if (sample != null)
            {
                history.add(sample);
            }
        }
        return history;
    }

    /** Returns null if the text is not a valid sample. */
    private static BatterySample readSample(String text)
    {
        String[] values = text.split(VALUE_END);
        if (values.length != 3)
        {
            return null;
        }

        try
        {
            long timeMillis = Long.parseLong(values[0]);
            int level = Integer.parseInt(values[1]);
            boolean charging = values[2].equals("1");
            return new BatterySample(timeMillis, level, charging);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }
}
