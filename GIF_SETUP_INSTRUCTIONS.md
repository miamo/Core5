# Adding Your Exercise GIFs

## Steps to add your GIFs:

1. **Save your push-up GIF** as `pushup_gif.gif`
2. **Save your squat GIF** as `squat_gif.gif`
3. **Save your plank GIF** as `plank_gif.gif`
4. **Place all files in the drawable directory**: 
   - `app/src/main/res/drawable/pushup_gif.gif`
   - `app/src/main/res/drawable/squat_gif.gif`
   - `app/src/main/res/drawable/plank_gif.gif`
5. **Rebuild and run the app**

## What's been configured:

✅ **Database updated** - Push-ups use `gifResName = "pushup_gif"`  
✅ **Database updated** - Squats use `gifResName = "squat_gif"`  
✅ **Database updated** - Plank uses `gifResName = "plank_gif"`  
✅ **Adapter updated** - Supports loading GIFs with Glide  
✅ **Detail view updated** - Shows GIFs in exercise details  
✅ **Fallback system** - Uses static icons if GIFs fail to load  

## How it works:

- The app will automatically load all three GIF files
- GIFs will be displayed in both the exercise library list and detail views
- If a GIF fails to load, it will show the corresponding static icon
- The same system works for other exercises (pull-ups, handstand)

## File locations:
```
app/src/main/res/drawable/pushup_gif.gif
app/src/main/res/drawable/squat_gif.gif
app/src/main/res/drawable/plank_gif.gif
```

Once you add all three files, the app will automatically use them for their respective exercises!
